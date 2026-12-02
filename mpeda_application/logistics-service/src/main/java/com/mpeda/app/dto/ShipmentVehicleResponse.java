package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Assigned vehicle and driver details for a shipment")
public record ShipmentVehicleResponse(
        @Schema(description = "Unique identifier of the vehicle assignment record", example = "66666666-6666-6666-6666-666666666666")
        UUID id,

        @Schema(description = "UUID of the associated shipment", example = "55555555-5555-5555-5555-555555555555")
        UUID shipmentId,

        @Schema(description = "UUID of the assigned transport vehicle", example = "33333333-3333-3333-3333-333333333333")
        UUID vehicleId,

        @Schema(description = "Full name of the driver (nullable)", example = "Rajan Nair")
        String driverName,

        @Schema(description = "Contact mobile number of the driver (nullable)", example = "+919876543210")
        String driverMobile,

        @Schema(description = "Timestamp when the vehicle was assigned", example = "2026-05-01T08:00:00Z")
        OffsetDateTime assignedAt) {
}
