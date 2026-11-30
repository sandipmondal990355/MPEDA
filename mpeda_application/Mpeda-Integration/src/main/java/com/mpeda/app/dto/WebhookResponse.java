package com.mpeda.app.dto;

import com.mpeda.app.enums.SubmissionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookResponse {
    private boolean received;
    private UUID submissionId;
    private SubmissionStatus status;
}