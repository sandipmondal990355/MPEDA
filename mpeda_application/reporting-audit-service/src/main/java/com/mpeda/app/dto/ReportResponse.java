package com.mpeda.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * format=JSON -> {@code rows} is filled; format=CSV -> {@code csv} holds the file content and {@code rows} is omitted.
 * {@code snapshot} is only used by the traceability report. {@code truncated} = more than 10,000 rows matched.
 */
@Schema(description = "Generated regulatory report payload. When format=JSON, 'rows' is populated and 'csv' is omitted; when format=CSV, 'csv' contains the CSV payload and 'rows' is omitted. 'snapshot' is populated only for TRACEABILITY reports when a stored traceability snapshot exists.")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReportResponse(
        @Schema(description = "UUID of the persisted report_runs execution record.", example = "3c4d5e6f-7a8b-9c0d-1e2f-3a4b5c6d7e8f")
        UUID runId,
        @Schema(description = "Catalog code of the executed report (TRACEABILITY, CATCH, PROCUREMENT, TRANSPORT, MPEDA_SUBMISSIONS, QUANTITY_BALANCE).", example = "CATCH")
        String reportCode,
        @Schema(description = "Human-readable name of the report definition.", example = "Catch Summary Report")
        String name,
        @Schema(description = "Output format used to render this report (JSON or CSV).", example = "JSON")
        String format,
        @Schema(description = "UTC timestamp when the report generation completed.", example = "2026-04-15T10:25:12.456Z")
        OffsetDateTime generatedAt,
        @Schema(description = "Normalized query parameters applied to this report run (null filters omitted).", example = "{\"dateFrom\":\"2026-01-01\",\"dateTo\":\"2026-01-31\"}")
        Map<String, String> parameters,
        @ArraySchema(
                arraySchema = @Schema(description = "Ordered list of column names for the report dataset.", example = "[\"eventTime\",\"catchId\",\"vesselId\",\"speciesId\",\"quantity\",\"unit\"]"),
                schema = @Schema(description = "Report column name", example = "eventTime")
        )
        List<String> columns,
        @ArraySchema(
                arraySchema = @Schema(description = "Report data rows when format=JSON (omitted when format=CSV).", nullable = true)
        )
        List<Map<String, Object>> rows,
        @Schema(description = "Report-specific aggregate summary metrics.", example = "{\"totalRecords\":42,\"totalQuantity\":15420.5}")
        Map<String, Object> summary,
        @Schema(description = "True if more than 10,000 rows matched the query and the dataset was truncated to 10,000 rows.", example = "false")
        boolean truncated,
        @Schema(description = "Raw JSON traceability snapshot (populated only for TRACEABILITY reports when a snapshot record exists; otherwise null).", nullable = true)
        @JsonRawValue String snapshot,
        @Schema(description = "RFC-4180 CSV text payload when format=CSV (omitted when format=JSON).", nullable = true)
        String csv) {
}
