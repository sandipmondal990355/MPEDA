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
public class ExternalStatusResponse {
    private UUID submissionId;
    private SubmissionStatus localStatus;
    private String externalReference;
    private String externalStatus;
    private String message;
    private OffsetDateTime receivedAt;
}
