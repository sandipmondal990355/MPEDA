package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Request payload to create a planned DRAFT vessel trip")
@Data
public class CreateTripRequest {

    public CreateTripRequest() {
    }

    @Schema(
            description = "* [REQUIRED] UUID of the fishing vessel (from Master-Data-Service)",
            example = "7f1c2a90-3b6e-4c1d-9a55-0a1b2c3d4e5f",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID vesselId;

    @Schema(
            description = "* [REQUIRED] UUID of the trip master / captain user (from Identity-Service)",
            example = "2a4e8c10-6b2d-4f9e-8c11-9b8a7c6d5e4f",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID masterUserId;

    @Schema(
            description = "[OPTIONAL] UUID of the departure harbour/port (from Master-Data-Service)",
            example = "5d2e9a40-1c7b-4e8a-9f33-112233445566",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private UUID departurePortId;

    @Schema(
            description = "* [REQUIRED] Planned departure timestamp in ISO-8601 format",
            example = "2026-10-15T05:00:00Z",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private OffsetDateTime plannedDepartureAt;
}
