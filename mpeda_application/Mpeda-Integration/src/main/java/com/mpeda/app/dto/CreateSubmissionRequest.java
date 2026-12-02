package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload to create a new MPEDA regulatory submission job")
public class CreateSubmissionRequest {

    @Schema(
            description = "* [REQUIRED] Domain entity type being submitted to MPEDA (e.g., VESSEL_TRIP, CATCH_CERTIFICATE, HEALTH_CERTIFICATE, EXPORT_CONSIGNMENT)",
            example = "CATCH_CERTIFICATE",
            maxLength = 60,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank
    @Size(max = 60)
    private String entityType;

    @Schema(
            description = "* [REQUIRED] Unique UUID of the source domain entity",
            example = "3fa85f64-5717-4562-b3fc-2c963f66afa6",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID entityId;

    @Schema(
            description = "* [REQUIRED] URI or storage reference to the serialized submission payload; used to compute payload SHA-256 digest",
            example = "s3://mpeda-submissions/2026/04/catch-cert-3fa85f64.json",
            maxLength = 1000,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank
    @Size(max = 1000)
    private String payloadReference;

    @Schema(
            description = "* [REQUIRED] Client-generated idempotency key to prevent duplicate submissions for the same entity",
            example = "catch-cert-3fa85f64-v1",
            maxLength = 120,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank
    @Size(max = 120)
    private String idempotencyKey;
}
