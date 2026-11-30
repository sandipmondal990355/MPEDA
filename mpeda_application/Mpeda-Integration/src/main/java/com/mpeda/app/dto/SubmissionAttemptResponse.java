package com.mpeda.app.dto;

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
public class SubmissionAttemptResponse {
    private UUID id;
    private UUID submissionId;
    private Integer attemptNo;
    private OffsetDateTime startedAt;
    private OffsetDateTime completedAt;
    private Integer httpStatus;
    private String responseCode;
    private String responseMessage;
    private boolean success;
}