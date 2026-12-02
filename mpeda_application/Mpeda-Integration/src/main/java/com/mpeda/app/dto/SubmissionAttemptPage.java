package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Paginated list of MPEDA submission transmission attempts ordered by attemptNo descending")
public class SubmissionAttemptPage {

    @ArraySchema(
            arraySchema = @Schema(description = "List of submission transmission attempts for the current page"),
            schema = @Schema(implementation = SubmissionAttemptResponse.class)
    )
    private List<SubmissionAttemptResponse> content;

    @Schema(description = "Zero-based current page index", example = "0")
    private int page;

    @Schema(description = "Number of items per page", example = "20")
    private int size;

    @Schema(description = "Total number of attempts across all pages", example = "3")
    private long totalElements;

    @Schema(description = "Total number of available pages", example = "1")
    private int totalPages;
}