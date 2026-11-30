package com.mpeda.app.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public record DashboardSummary(
        LocalDate dateFrom,
        LocalDate dateTo,
        OffsetDateTime generatedAt,
        long totalAuditEvents,
        long distinctActors,
        Map<String, Long> eventsByAction,
        Map<String, Long> eventsByEntityType,
        Map<String, Long> reportRunsByStatus,
        long catchRecords,
        BigDecimal totalCatchQuantity,
        long procurements,
        long transportEvents,
        Map<String, Long> mpedaSubmissionsByStatus) {

    /** Metrics as stored in dashboard_snapshots.metrics_json. */
    public Map<String, Object> metrics() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("dateFrom", dateFrom);
        m.put("dateTo", dateTo);
        m.put("generatedAt", generatedAt);
        m.put("totalAuditEvents", totalAuditEvents);
        m.put("distinctActors", distinctActors);
        m.put("eventsByAction", eventsByAction);
        m.put("eventsByEntityType", eventsByEntityType);
        m.put("reportRunsByStatus", reportRunsByStatus);
        m.put("catchRecords", catchRecords);
        m.put("totalCatchQuantity", totalCatchQuantity);
        m.put("procurements", procurements);
        m.put("transportEvents", transportEvents);
        m.put("mpedaSubmissionsByStatus", mpedaSubmissionsByStatus);
        return m;
    }
}
