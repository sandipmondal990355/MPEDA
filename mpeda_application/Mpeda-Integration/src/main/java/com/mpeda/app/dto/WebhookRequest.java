package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Inbound callback payload sent by the external MPEDA portal to report asynchronous submission status updates")
public class WebhookRequest {

    @Schema(
            description = "* [REQUIRED] External reference number issued by the MPEDA portal upon submission",
            example = "MPEDA-EXT-2026-000482",
            maxLength = 150,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank
    @Size(max = 150)
    private String externalReference;

    @Schema(
            description = "* [REQUIRED] External status reported by MPEDA (mapped values: ACKNOWLEDGED, ACCEPTED, APPROVED, PROCESSED, REJECTED, DECLINED, RECEIVED, SUBMITTED, PENDING, IN_PROGRESS; unmapped values are recorded in history only)",
            example = "ACKNOWLEDGED",
            maxLength = 80,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank
    @Size(max = 80)
    private String status;

    @Schema(
            description = "[OPTIONAL] Human-readable status remark, acknowledgement note, or rejection reason from MPEDA",
            example = "Catch certificate validated and approved by MPEDA officer",
            maxLength = 1000,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 1000)
    private String message;
}