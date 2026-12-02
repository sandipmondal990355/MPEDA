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
@Schema(description = "MPEDA submission job details and current lifecycle state")
public class SubmissionResponse {

    @Schema(description = "Unique submission UUID", example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
    private UUID id;

    @Schema(description = "System-generated MPEDA submission number (format: MPEDA-YYYYMMDD-XXXXXXXX)", example = "MPEDA-20260415-9F2A1B3C")
    private String submissionNo;

    @Schema(description = "Source domain entity type", example = "CATCH_CERTIFICATE")
    private String entityType;

    @Schema(description = "UUID of the source domain entity", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID entityId;

    @Schema(description = "Client-supplied idempotency key", example = "catch-cert-3fa85f64-v1")
    private String idempotencyKey;

    @Schema(description = "Current submission lifecycle status (CREATED, QUEUED, SUBMITTED, ACKNOWLEDGED, REJECTED, RETRYING, FAILED)", example = "SUBMITTED")
    private SubmissionStatus status;

    @Schema(description = "External reference number assigned by the MPEDA portal (null until accepted)", example = "MPEDA-EXT-2026-000482")
    private String externalReference;

    @Schema(description = "Error code from the most recent failed or rejected attempt/callback", example = "HTTP_502")
    private String lastErrorCode;

    @Schema(description = "Error description from the most recent failed or rejected attempt/callback", example = "MPEDA portal gateway timeout")
    private String lastErrorMessage;

    @Schema(description = "Timestamp when the submission job was created", example = "2026-04-15T10:15:30Z")
    private OffsetDateTime createdAt;

    @Schema(description = "Timestamp when the submission job was last updated", example = "2026-04-15T10:16:02Z")
    private OffsetDateTime updatedAt;
}