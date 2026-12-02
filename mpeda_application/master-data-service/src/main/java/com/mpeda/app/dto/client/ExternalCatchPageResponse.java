package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Paged response wrapper matching Catch-Service PageResponse.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Paged catch record response received from Catch-Service")
public class ExternalCatchPageResponse {

    @Schema(description = "List of catch record entries on the current page")
    @Builder.Default
    private List<Map<String, Object>> content = new ArrayList<>();

    @Schema(description = "Zero-based page index", example = "0")
    private int page;

    @Schema(description = "Page size", example = "20")
    private int size;

    @Schema(description = "Total number of matching catch records", example = "15")
    private long totalElements;

    @Schema(description = "Total number of pages", example = "1")
    private int totalPages;

    @Schema(description = "True if this is the last page", example = "true")
    private boolean last;
}

