package com.mpeda.app.dto;

import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CreateShipmentRequest(
        @NotNull UUID sourceLocationId,
        @NotNull UUID destinationPlantId,
        @NotNull OffsetDateTime plannedAt) {
}
