package com.mpeda.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonRawValue;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * format=JSON -> {@code rows} is filled; format=CSV -> {@code csv} holds the file content and {@code rows} is omitted.
 * {@code snapshot} is only used by the traceability report. {@code truncated} = more than 10,000 rows matched.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReportResponse(
        UUID runId,
        String reportCode,
        String name,
        String format,
        OffsetDateTime generatedAt,
        Map<String, String> parameters,
        List<String> columns,
        List<Map<String, Object>> rows,
        Map<String, Object> summary,
        boolean truncated,
        @JsonRawValue String snapshot,
        String csv) {
}
