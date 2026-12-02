package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Details of an individual transmission attempt to the external MPEDA portal")
public class SubmissionAttemptResponse {

    @Schema(description = "Unique attempt UUID", example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
    private UUID id;

    @Schema(description = "Parent submission UUID", example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
    private UUID submissionId;

    @Schema(description = "Sequential 1-based attempt number", example = "1")
    private Integer attemptNo;

    @Schema(description = "Timestamp when the HTTP transmission attempt started", example = "2026-04-15T10:15:45Z")
    private OffsetDateTime startedAt;

    @Schema(description = "Timestamp when the HTTP transmission attempt finished", example = "2026-04-15T10:15:46Z")
    private OffsetDateTime completedAt;

    @Schema(description = "HTTP status code returned by the MPEDA portal (null on network/timeout failure)", example = "200")
    private Integer httpStatus;

    @Schema(description = "Response or error code returned by the MPEDA portal", example = "ACCEPTED")
    private String responseCode;

    @Schema(description = "Response or error message returned by the MPEDA portal", example = "Submission queued for officer review")
    private String responseMessage;

    @Schema(description = "Whether the attempt was accepted by the MPEDA portal", example = "true")
    private boolean success;
}