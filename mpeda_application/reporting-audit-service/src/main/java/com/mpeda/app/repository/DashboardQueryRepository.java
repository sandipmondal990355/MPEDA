package com.mpeda.app.repository;

import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Repository
public class DashboardQueryRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public DashboardQueryRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static MapSqlParameterSource range(OffsetDateTime from, OffsetDateTime to) {
        return new MapSqlParameterSource().addValue("dateFrom", from).addValue("dateTo", to);
    }

    public long totalEvents(OffsetDateTime from, OffsetDateTime to) {
        return scalarLong("SELECT count(*) FROM audit_events WHERE event_time >= :dateFrom AND event_time < :dateTo", from, to);
    }

    public long distinctActors(OffsetDateTime from, OffsetDateTime to) {
        return scalarLong("SELECT count(DISTINCT actor_user_id) FROM audit_events WHERE event_time >= :dateFrom AND event_time < :dateTo", from, to);
    }

    public Map<String, Long> eventsByAction(OffsetDateTime from, OffsetDateTime to) {
        return grouped("SELECT action AS k, count(*) AS v FROM audit_events WHERE event_time >= :dateFrom AND event_time < :dateTo"
                + " GROUP BY action ORDER BY v DESC, k LIMIT 20", from, to);
    }

    public Map<String, Long> eventsByEntityType(OffsetDateTime from, OffsetDateTime to) {
        return grouped("SELECT entity_type AS k, count(*) AS v FROM audit_events WHERE event_time >= :dateFrom AND event_time < :dateTo"
                + " GROUP BY entity_type ORDER BY v DESC, k LIMIT 20", from, to);
    }

    public Map<String, Long> reportRunsByStatus(OffsetDateTime from, OffsetDateTime to) {
        return grouped("SELECT status AS k, count(*) AS v FROM report_runs WHERE started_at >= :dateFrom AND started_at < :dateTo"
                + " GROUP BY status ORDER BY k", from, to);
    }

    public long catchRecords(OffsetDateTime from, OffsetDateTime to) {
        return scalarLong("SELECT count(*) FROM audit_events WHERE entity_type = 'CATCH_RECORD' AND action = 'CREATED'"
                + " AND event_time >= :dateFrom AND event_time < :dateTo", from, to);
    }

    public BigDecimal totalCatchQuantity(OffsetDateTime from, OffsetDateTime to) {
        BigDecimal v = jdbc.queryForObject("SELECT COALESCE(SUM(q), 0) FROM (SELECT " + ReportQueryRepository.QTY + " AS q FROM audit_events"
                + " WHERE entity_type = 'CATCH_RECORD' AND action = 'CREATED' AND event_time >= :dateFrom AND event_time < :dateTo) t",
                range(from, to), BigDecimal.class);
        return v == null ? BigDecimal.ZERO : v;
    }

    public long procurements(OffsetDateTime from, OffsetDateTime to) {
        return scalarLong("SELECT count(*) FROM audit_events WHERE entity_type = 'PROCUREMENT' AND action = 'CREATED'"
                + " AND event_time >= :dateFrom AND event_time < :dateTo", from, to);
    }

    public long transportEvents(OffsetDateTime from, OffsetDateTime to) {
        return scalarLong("SELECT count(*) FROM audit_events WHERE entity_type = 'SHIPMENT'"
                + " AND event_time >= :dateFrom AND event_time < :dateTo", from, to);
    }

    /** Current status of each MPEDA submission last touched inside the range. */
    public Map<String, Long> mpedaSubmissionsByStatus(OffsetDateTime from, OffsetDateTime to) {
        return grouped("""
                SELECT COALESCE(upper(status), 'UNKNOWN') AS k, count(*) AS v FROM (
                    SELECT DISTINCT ON (entity_id) after_data->>'status' AS status, event_time
                    FROM audit_events WHERE entity_type = 'MPEDA_SUBMISSION'
                    ORDER BY entity_id, event_time DESC, id DESC
                ) latest
                WHERE event_time >= :dateFrom AND event_time < :dateTo
                GROUP BY 1 ORDER BY v DESC, k""", from, to);
    }

    private long scalarLong(String sql, OffsetDateTime from, OffsetDateTime to) {
        Long v = jdbc.queryForObject(sql, range(from, to), Long.class);
        return v == null ? 0 : v;
    }

    private Map<String, Long> grouped(String sql, OffsetDateTime from, OffsetDateTime to) {
        return jdbc.query(sql, range(from, to), (ResultSetExtractor<Map<String, Long>>) rs -> {
            Map<String, Long> m = new LinkedHashMap<>();
            while (rs.next()) {
                m.put(rs.getString("k"), rs.getLong("v"));
            }
            return m;
        });
    }
}
