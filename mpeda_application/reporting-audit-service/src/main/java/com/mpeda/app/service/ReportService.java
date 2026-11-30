package com.mpeda.app.service;

import com.mpeda.app.dto.ReportFormat;
import com.mpeda.app.dto.ReportResponse;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.NotFoundException;
import com.mpeda.app.entity.ReportDefinition;
import com.mpeda.app.entity.ReportRun;
import com.mpeda.app.repository.ReportDefinitionRepository;
import com.mpeda.app.repository.ReportQueryRepository;
import com.mpeda.app.repository.ReportRunRepository;
import com.mpeda.app.repository.TraceabilitySnapshotRepository;
import com.mpeda.app.util.Csv;
import com.mpeda.app.util.DateRange;
import com.mpeda.app.util.JsonPayload;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Builds the six reports. Each call is recorded in report_runs (RUNNING -> COMPLETED/FAILED).
 * Client errors (400/404) are raised before a run is recorded.
 */
@Service
public class ReportService {

    static final int MAX_ROWS = 10_000;
    static final UUID SYSTEM_USER = new UUID(0L, 0L);

    private static final List<String> TIMELINE_COLUMNS =
            List.of("eventTime", "entityType", "entityId", "action", "actorType", "actorUserId");

    private final ReportQueryRepository reports;
    private final ReportDefinitionRepository definitions;
    private final ReportRunRepository runs;
    private final TraceabilitySnapshotRepository snapshots;

    public ReportService(ReportQueryRepository reports, ReportDefinitionRepository definitions,
                         ReportRunRepository runs, TraceabilitySnapshotRepository snapshots) {
        this.reports = reports;
        this.definitions = definitions;
        this.runs = runs;
        this.snapshots = snapshots;
    }

    /** What a report body produces before it is wrapped into a ReportResponse. */
    private record Body(List<String> columns, List<Map<String, Object>> rows, Map<String, Object> summary,
                        boolean truncated, String snapshotJson) {
    }

    // 3. traceability ---------------------------------------------------------------------------------------

    public ReportResponse traceability(UUID lotId, String format, UUID userId) {
        if (lotId == null) {
            throw new BadRequestException("lotId is required");
        }
        ReportFormat fmt = ReportFormat.parse(format);
        // A stored snapshot is used when there is one; otherwise the report is built live from the audit events
        // that reference the lot. 404 only when neither exists.
        var snapshot = snapshots.findFirstByLotIdOrderBySnapshotAtDesc(lotId);
        List<Map<String, Object>> timeline = reports.lotTimeline(lotId, MAX_ROWS + 1);
        if (snapshot.isEmpty() && timeline.isEmpty()) {
            throw new NotFoundException("No traceability data found for lot " + lotId);
        }
        Map<String, String> params = params("lotId", lotId);
        return run("TRACEABILITY", params, fmt, userId, () -> {
            boolean truncated = timeline.size() > MAX_ROWS;
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("lotId", lotId);
            summary.put("source", snapshot.isPresent() ? "SNAPSHOT" : "AUDIT_EVENTS");
            snapshot.ifPresent(s -> {
                summary.put("snapshotId", s.getId());
                summary.put("snapshotAt", s.getSnapshotAt());
                summary.put("checksum", s.getChecksum().trim());
            });
            summary.put("timelineEvents", Math.min(timeline.size(), MAX_ROWS));
            return new Body(TIMELINE_COLUMNS, trim(timeline), summary, truncated, snapshot.map(s -> s.getSnapshotJson()).orElse(null));
        });
    }

    // 4. catch ----------------------------------------------------------------------------------------------

    public ReportResponse catchReport(LocalDate dateFrom, LocalDate dateTo, UUID vesselId, UUID speciesId,
                                      String format, UUID userId) {
        DateRange range = DateRange.required(dateFrom, dateTo);
        ReportFormat fmt = ReportFormat.parse(format);
        Map<String, String> params = params("dateFrom", dateFrom, "dateTo", dateTo, "vesselId", vesselId, "speciesId", speciesId);
        return run("CATCH", params, fmt, userId, () -> {
            List<Map<String, Object>> rows = reports.catchRows(range.from(), range.toExclusive(), vesselId, speciesId, MAX_ROWS + 1);
            boolean truncated = rows.size() > MAX_ROWS;
            rows = trim(rows);
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("totalRecords", rows.size());
            summary.put("totalQuantity", sum(rows, "quantity"));
            summary.put("quantityBySpecies", sumBy(rows, "speciesId", "quantity"));
            return new Body(List.of("eventTime", "catchId", "vesselId", "speciesId", "quantity", "unit"), rows, summary, truncated, null);
        });
    }

    // 5. procurement ----------------------------------------------------------------------------------------

    public ReportResponse procurement(LocalDate dateFrom, LocalDate dateTo, UUID buyerId, UUID sellerId,
                                      String format, UUID userId) {
        DateRange range = DateRange.required(dateFrom, dateTo);
        ReportFormat fmt = ReportFormat.parse(format);
        Map<String, String> params = params("dateFrom", dateFrom, "dateTo", dateTo, "buyerId", buyerId, "sellerId", sellerId);
        return run("PROCUREMENT", params, fmt, userId, () -> {
            List<Map<String, Object>> rows = reports.procurementRows(range.from(), range.toExclusive(), buyerId, sellerId, MAX_ROWS + 1);
            boolean truncated = rows.size() > MAX_ROWS;
            rows = trim(rows);
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("totalRecords", rows.size());
            summary.put("totalQuantity", sum(rows, "quantity"));
            summary.put("totalAmount", sum(rows, "amount"));
            return new Body(List.of("eventTime", "procurementId", "buyerId", "sellerId", "lotId", "quantity", "unit", "amount"),
                    rows, summary, truncated, null);
        });
    }

    // 6. transport ------------------------------------------------------------------------------------------

    public ReportResponse transport(LocalDate dateFrom, LocalDate dateTo, UUID plantId, String format, UUID userId) {
        DateRange range = DateRange.required(dateFrom, dateTo);
        ReportFormat fmt = ReportFormat.parse(format);
        Map<String, String> params = params("dateFrom", dateFrom, "dateTo", dateTo, "plantId", plantId);
        return run("TRANSPORT", params, fmt, userId, () -> {
            List<Map<String, Object>> rows = reports.transportRows(range.from(), range.toExclusive(), plantId, MAX_ROWS + 1);
            boolean truncated = rows.size() > MAX_ROWS;
            rows = trim(rows);
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("totalEvents", rows.size());
            summary.put("eventsByAction", countBy(rows, "action"));
            return new Body(List.of("eventTime", "shipmentId", "action", "plantId", "status", "vehicleId"), rows, summary, truncated, null);
        });
    }

    // 7. MPEDA submissions ----------------------------------------------------------------------------------

    public ReportResponse mpedaSubmissions(LocalDate dateFrom, LocalDate dateTo, String status, String format, UUID userId) {
        DateRange range = DateRange.required(dateFrom, dateTo);
        ReportFormat fmt = ReportFormat.parse(format);
        String st = status == null || status.isBlank() ? null : status.trim().toUpperCase(Locale.ROOT);
        Map<String, String> params = params("dateFrom", dateFrom, "dateTo", dateTo, "status", st);
        return run("MPEDA_SUBMISSIONS", params, fmt, userId, () -> {
            List<Map<String, Object>> rows = reports.mpedaRows(range.from(), range.toExclusive(), st, MAX_ROWS + 1);
            boolean truncated = rows.size() > MAX_ROWS;
            rows = trim(rows);
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("totalSubmissions", rows.size());
            summary.put("submissionsByStatus", countBy(rows, "status"));
            return new Body(List.of("submissionId", "lastEventAt", "action", "status", "referenceNo", "lotId"), rows, summary, truncated, null);
        });
    }

    // 8. quantity balance -----------------------------------------------------------------------------------

    public ReportResponse quantityBalance(UUID sourceId, UUID speciesId, String format, UUID userId) {
        ReportFormat fmt = ReportFormat.parse(format);
        Map<String, String> params = params("sourceId", sourceId, "speciesId", speciesId);
        return run("QUANTITY_BALANCE", params, fmt, userId, () -> {
            List<Map<String, Object>> rows = reports.quantityBalanceRows(sourceId, speciesId, MAX_ROWS + 1);
            boolean truncated = rows.size() > MAX_ROWS;
            rows = trim(rows);
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("groups", rows.size());
            summary.put("totalBalance", sum(rows, "balance"));
            return new Body(List.of("sourceId", "speciesId", "totalCredit", "totalDebit", "balance", "entries"), rows, summary, truncated, null);
        });
    }

    // run bookkeeping ---------------------------------------------------------------------------------------

    private ReportResponse run(String code, Map<String, String> params, ReportFormat fmt, UUID userId, Supplier<Body> body) {
        ReportDefinition def = definitions.findByReportCodeAndActiveTrue(code)
                .orElseThrow(() -> new NotFoundException("Report definition " + code + " is missing or inactive"));

        ReportRun run = new ReportRun();
        run.setReportDefinitionId(def.getId());
        run.setRequestedBy(userId != null ? userId : SYSTEM_USER);
        run.setParametersJson(JsonPayload.toJson(params));
        run.setStatus("RUNNING");
        run.setStartedAt(OffsetDateTime.now());
        run = runs.save(run);

        Body b;
        try {
            b = body.get();
        } catch (RuntimeException e) {
            finish(run, "FAILED");
            throw e;
        }
        finish(run, "COMPLETED");

        boolean csv = fmt == ReportFormat.CSV;
        return new ReportResponse(run.getId(), code, def.getName(), fmt.name(), OffsetDateTime.now(), params, b.columns(),
                csv ? null : b.rows(), b.summary(), b.truncated(), b.snapshotJson(),
                csv ? Csv.write(b.columns(), b.rows()) : null);
    }

    private void finish(ReportRun run, String status) {
        run.setStatus(status);
        run.setCompletedAt(OffsetDateTime.now());
        runs.save(run);
    }

    // small helpers -----------------------------------------------------------------------------------------

    /** key/value pairs; null values are skipped. */
    static Map<String, String> params(Object... kv) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            if (kv[i + 1] != null) {
                m.put((String) kv[i], kv[i + 1].toString());
            }
        }
        return m;
    }

    static List<Map<String, Object>> trim(List<Map<String, Object>> rows) {
        return rows.size() > MAX_ROWS ? new ArrayList<>(rows.subList(0, MAX_ROWS)) : rows;
    }

    static BigDecimal sum(List<Map<String, Object>> rows, String column) {
        BigDecimal total = BigDecimal.ZERO;
        for (Map<String, Object> r : rows) {
            if (r.get(column) instanceof BigDecimal v) {
                total = total.add(v);
            }
        }
        return total;
    }

    static Map<String, BigDecimal> sumBy(List<Map<String, Object>> rows, String keyColumn, String valueColumn) {
        Map<String, BigDecimal> m = new LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            if (r.get(valueColumn) instanceof BigDecimal v) {
                m.merge(String.valueOf(r.get(keyColumn)), v, BigDecimal::add);
            }
        }
        return m;
    }

    static Map<String, Long> countBy(List<Map<String, Object>> rows, String column) {
        Map<String, Long> m = new LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            m.merge(String.valueOf(r.get(column)), 1L, Long::sum);
        }
        return m;
    }
}
