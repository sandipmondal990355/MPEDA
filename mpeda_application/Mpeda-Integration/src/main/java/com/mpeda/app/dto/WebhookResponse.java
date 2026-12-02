package com.mpeda.app.dto;

import com.mpeda.app.enums.SubmissionStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Acknowledgement returned to the MPEDA portal after processing an inbound webhook callback")
public class WebhookResponse {

    @Schema(description = "Indicates whether the webhook callback was successfully processed (including idempotent replays)", example = "true")
    private boolean received;

    @Schema(description = "Matched local submission UUID", example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
    private UUID submissionId;

    @Schema(description = "Resulting local submission lifecycle status after applying the callback", example = "ACKNOWLEDGED")
    private SubmissionStatus status;
}