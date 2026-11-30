package com.mpeda.app.repository;

import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSetMetaData;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** SQL for the report rows (JSONB filtering/aggregation is easier in plain SQL than in JPA). Every value is bound as a parameter; only fixed fragments are concatenated. */
@Repository
public class ReportQueryRepository {

    /** Numeric value of after_data.quantity, NULL when absent or not a plain number. */
    static final String QTY = "CASE WHEN after_data->>'quantity' ~ '^[-]{0,1}[0-9]+([.][0-9]+){0,1}$'"
            + " THEN CAST(after_data->>'quantity' AS numeric) END";
    static final String AMOUNT = "CASE WHEN after_data->>'amount' ~ '^[-]{0,1}[0-9]+([.][0-9]+){0,1}$'"
            + " THEN CAST(after_data->>'amount' AS numeric) END";

    private final NamedParameterJdbcTemplate jdbc;

    public ReportQueryRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Audit events about the lot itself, or that mention it as after_data.lotId. */
    public List<Map<String, Object>> lotTimeline(UUID lotId, int limit) {
        var p = new MapSqlParameterSource().addValue("lotId", lotId).addValue("lotText", lotId.toString()).addValue("limit", limit);
        return rows("""
                SELECT event_time AS "eventTime", entity_type AS "entityType", entity_id AS "entityId", action AS "action",
                       actor_type AS "actorType", actor_user_id AS "actorUserId"
                FROM audit_events
                WHERE entity_id = :lotId OR lower(after_data->>'lotId') = :lotText
                ORDER BY event_time ASC, id LIMIT :limit""", p);
    }

    // ---- catch -------------------------------------------------------------------------------------------

    public List<Map<String, Object>> catchRows(OffsetDateTime from, OffsetDateTime to, UUID vesselId, UUID speciesId, int limit) {
        var p = range(from, to, limit);
        StringBuilder sql = new StringBuilder("""
                SELECT event_time AS "eventTime", entity_id AS "catchId", after_data->>'vesselId' AS "vesselId",
                       after_data->>'speciesId' AS "speciesId", {QTY} AS "quantity", after_data->>'unit' AS "unit"
                FROM audit_events
                WHERE entity_type = 'CATCH_RECORD' AND action = 'CREATED' AND event_time >= :dateFrom AND event_time < :dateTo""".replace("{QTY}", QTY));
        jsonUuidFilter(sql, p, "vesselId", vesselId);
        jsonUuidFilter(sql, p, "speciesId", speciesId);
        sql.append(" ORDER BY event_time, id LIMIT :limit");
        return rows(sql.toString(), p);
    }

    // ---- procurement -------------------------------------------------------------------------------------

    public List<Map<String, Object>> procurementRows(OffsetDateTime from, OffsetDateTime to, UUID buyerId, UUID sellerId, int limit) {
        var p = range(from, to, limit);
        StringBuilder sql = new StringBuilder("""
                SELECT event_time AS "eventTime", entity_id AS "procurementId", after_data->>'buyerId' AS "buyerId",
                       after_data->>'sellerId' AS "sellerId", after_data->>'lotId' AS "lotId", {QTY} AS "quantity", after_data->>'unit' AS "unit", {AMOUNT} AS "amount"
                FROM audit_events
                WHERE entity_type = 'PROCUREMENT' AND action = 'CREATED' AND event_time >= :dateFrom AND event_time < :dateTo"""
                .replace("{QTY}", QTY).replace("{AMOUNT}", AMOUNT));
        jsonUuidFilter(sql, p, "buyerId", buyerId);
        jsonUuidFilter(sql, p, "sellerId", sellerId);
        sql.append(" ORDER BY event_time, id LIMIT :limit");
        return rows(sql.toString(), p);
    }

    // ---- transport ---------------------------------------------------------------------------------------

    public List<Map<String, Object>> transportRows(OffsetDateTime from, OffsetDateTime to, UUID plantId, int limit) {
        var p = range(from, to, limit);
        StringBuilder sql = new StringBuilder("""
                SELECT event_time AS "eventTime", entity_id AS "shipmentId", action AS "action",
                       after_data->>'plantId' AS "plantId", after_data->>'status' AS "status", after_data->>'vehicleId' AS "vehicleId"
                FROM audit_events
                WHERE entity_type = 'SHIPMENT' AND event_time >= :dateFrom AND event_time < :dateTo""");
        jsonUuidFilter(sql, p, "plantId", plantId);
        sql.append(" ORDER BY event_time, id LIMIT :limit");
        return rows(sql.toString(), p);
    }

    // ---- MPEDA submissions (current state = latest event per submission) --------------------------------

    public List<Map<String, Object>> mpedaRows(OffsetDateTime from, OffsetDateTime to, String status, int limit) {
        var p = range(from, to, limit);
        StringBuilder sql = new StringBuilder("""
                SELECT * FROM (
                    SELECT DISTINCT ON (entity_id)
                           entity_id AS "submissionId", event_time AS "lastEventAt", action AS "action",
                           after_data->>'status' AS "status", after_data->>'referenceNo' AS "referenceNo",
                           after_data->>'lotId' AS "lotId"
                    FROM audit_events
                    WHERE entity_type = 'MPEDA_SUBMISSION'
                    ORDER BY entity_id, event_time DESC, id DESC
                ) latest
                WHERE "lastEventAt" >= :dateFrom AND "lastEventAt" < :dateTo""");
        if (status != null) {
            sql.append(" AND upper(\"status\") = :status");
            p.addValue("status", status);
        }
        sql.append(" ORDER BY \"lastEventAt\", \"submissionId\" LIMIT :limit");
        return rows(sql.toString(), p);
    }

    // ---- quantity balance --------------------------------------------------------------------------------

    public List<Map<String, Object>> quantityBalanceRows(UUID sourceId, UUID speciesId, int limit) {
        var p = new MapSqlParameterSource().addValue("limit", limit);
        StringBuilder sql = new StringBuilder("""
                SELECT "sourceId", "speciesId",
                       COALESCE(SUM(CASE WHEN action = 'CREDIT' THEN q ELSE 0 END), 0) AS "totalCredit",
                       COALESCE(SUM(CASE WHEN action = 'DEBIT' THEN q ELSE 0 END), 0) AS "totalDebit",
                       COALESCE(SUM(CASE WHEN action = 'CREDIT' THEN q ELSE -q END), 0) AS "balance",
                       COUNT(*) AS "entries"
                FROM (
                    SELECT action, after_data->>'sourceId' AS "sourceId", after_data->>'speciesId' AS "speciesId", {QTY} AS q
                    FROM audit_events
                    WHERE entity_type = 'QUANTITY_LEDGER' AND action IN ('CREDIT', 'DEBIT')""".replace("{QTY}", QTY));
        jsonUuidFilter(sql, p, "sourceId", sourceId);
        jsonUuidFilter(sql, p, "speciesId", speciesId);
        sql.append(") t WHERE q IS NOT NULL GROUP BY \"sourceId\", \"speciesId\" ORDER BY \"sourceId\", \"speciesId\" LIMIT :limit");
        return rows(sql.toString(), p);
    }

    // ---- helpers -----------------------------------------------------------------------------------------

    private static MapSqlParameterSource range(OffsetDateTime from, OffsetDateTime to, int limit) {
        return new MapSqlParameterSource().addValue("dateFrom", from).addValue("dateTo", to).addValue("limit", limit);
    }

    /** Appends "AND lower(after_data->>'key') = :key" when the value is present. */
    private static void jsonUuidFilter(StringBuilder sql, MapSqlParameterSource p, String key, UUID value) {
        if (value != null) {
            sql.append(" AND lower(after_data->>'").append(key).append("') = :").append(key);
            p.addValue(key, value.toString());
        }
    }

    /** Runs a query and returns each row as an ordered map keyed by column label; timestamps become ISO-8601 strings. */
    private List<Map<String, Object>> rows(String sql, MapSqlParameterSource p) {
        return jdbc.query(sql, p, (ResultSetExtractor<List<Map<String, Object>>>) rs -> {
            ResultSetMetaData md = rs.getMetaData();
            int n = md.getColumnCount();
            List<Map<String, Object>> out = new ArrayList<>();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= n; i++) {
                    Object v = rs.getObject(i);
                    if (v instanceof Timestamp ts) {
                        v = ts.toInstant().toString();
                    }
                    row.put(md.getColumnLabel(i), v);
                }
                out.add(row);
            }
            return out;
        });
    }
}
