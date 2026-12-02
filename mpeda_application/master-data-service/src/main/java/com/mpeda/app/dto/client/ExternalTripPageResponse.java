package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Paged response wrapper matching Vessel-Trip-Service PageResponse.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Paged trip response received from Vessel-Trip-Service")
public class ExternalTripPageResponse {

    @Schema(description = "List of trips on the current page")
    @Builder.Default
    private List<ExternalTripDto> content = new ArrayList<>();

    @Schema(description = "Zero-based page index", example = "0")
    private int page;

    @Schema(description = "Page size", example = "20")
    private int size;

    @Schema(description = "Total number of matching trips", example = "12")
    private long totalElements;

    @Schema(description = "Total number of pages", example = "1")
    private int totalPages;

    @Schema(description = "True if this is the last page", example = "true")
    private boolean last;
}

