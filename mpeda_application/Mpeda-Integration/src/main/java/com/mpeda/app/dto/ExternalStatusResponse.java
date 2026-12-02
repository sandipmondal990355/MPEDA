package com.mpeda.app.dto;

import com.mpeda.app.enums.SubmissionStatus;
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
@Schema(description = "Combined local submission status and latest external status received from the MPEDA portal")
public class ExternalStatusResponse {

    @Schema(description = "Submission UUID", example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
    private UUID submissionId;

    @Schema(description = "Current local submission lifecycle status (CREATED, QUEUED, SUBMITTED, ACKNOWLEDGED, REJECTED, RETRYING, FAILED)", example = "ACKNOWLEDGED")
    private SubmissionStatus localStatus;

    @Schema(description = "External reference number assigned by MPEDA", example = "MPEDA-EXT-2026-000482")
    private String externalReference;

    @Schema(description = "Most recent status string reported by the MPEDA portal (null if no external update received yet)", example = "ACKNOWLEDGED")
    private String externalStatus;

    @Schema(description = "Most recent message accompanying the external status update", example = "Approved by MPEDA regional office")
    private String message;

    @Schema(description = "Timestamp when the latest external status update was received", example = "2026-04-15T11:05:12Z")
    private OffsetDateTime receivedAt;
}
