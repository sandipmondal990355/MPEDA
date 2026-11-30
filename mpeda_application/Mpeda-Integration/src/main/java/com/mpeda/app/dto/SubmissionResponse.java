package com.mpeda.app.dto;

import com.mpeda.app.enums.SubmissionStatus;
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
public class SubmissionResponse {
    private UUID id;
    private String submissionNo;
    private String entityType;
    private UUID entityId;
    private String idempotencyKey;
    private SubmissionStatus status;
    private String externalReference;
    private String lastErrorCode;
    private String lastErrorMessage;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}