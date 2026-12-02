package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Request payload for creating a new shipment in CREATED status")
public record CreateShipmentRequest(
        @Schema(description = "* [REQUIRED] UUID of the source landing centre / origin location",
                example = "11111111-1111-1111-1111-111111111111",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull UUID sourceLocationId,

        @Schema(description = "* [REQUIRED] UUID of the destination processing plant",
                example = "22222222-2222-2222-2222-222222222222",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull UUID destinationPlantId,

        @Schema(description = "* [REQUIRED] Planned dispatch timestamp in ISO-8601 format",
                example = "2026-05-01T08:30:00Z",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull OffsetDateTime plannedAt) {
}
