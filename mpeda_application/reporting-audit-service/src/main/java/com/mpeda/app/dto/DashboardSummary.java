package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Schema(description = "Aggregated operational, audit, and regulatory compliance summary metrics over a UTC date range (defaults to the last 30 days).")
public record DashboardSummary(
        @Schema(description = "Inclusive UTC start date of the summary window.", example = "2026-03-17")
        LocalDate dateFrom,
        @Schema(description = "Inclusive UTC end date of the summary window.", example = "2026-04-15")
        LocalDate dateTo,
        @Schema(description = "UTC timestamp when the summary metrics were computed.", example = "2026-04-15T10:20:00.000Z")
        OffsetDateTime generatedAt,
        @Schema(description = "Total number of audit events recorded within the date range.", example = "1284")
        long totalAuditEvents,
        @Schema(description = "Count of distinct non-null actor user IDs within the date range.", example = "47")
        long distinctActors,
        @Schema(description = "Audit event counts grouped by normalized action name.", example = "{\"CATCH_RECORDED\":310,\"LOT_CREATED\":220,\"MPEDA_SUBMITTED\":95}")
        Map<String, Long> eventsByAction,
        @Schema(description = "Audit event counts grouped by domain entity type.", example = "{\"CATCH\":310,\"LOT\":415,\"PROCUREMENT\":240,\"SHIPMENT\":195}")
        Map<String, Long> eventsByEntityType,
        @Schema(description = "Report run counts grouped by execution status (RUNNING, COMPLETED, FAILED).", example = "{\"COMPLETED\":64,\"FAILED\":1}")
        Map<String, Long> reportRunsByStatus,
        @Schema(description = "Total catch records logged in the date range.", example = "310")
        long catchRecords,
        @Schema(description = "Sum of catch quantities recorded in the date range.", example = "48250.75")
        BigDecimal totalCatchQuantity,
        @Schema(description = "Total procurement events logged in the date range.", example = "240")
        long procurements,
        @Schema(description = "Total transport/shipment events logged in the date range.", example = "195")
        long transportEvents,
        @Schema(description = "MPEDA submission counts grouped by submission status.", example = "{\"SUBMITTED\":45,\"APPROVED\":38,\"REJECTED\":12}")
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
