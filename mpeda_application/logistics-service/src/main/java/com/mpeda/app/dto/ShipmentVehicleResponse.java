package com.mpeda.app.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ShipmentVehicleResponse(
        UUID id,
        UUID shipmentId,
        UUID vehicleId,
        String driverName,
        String driverMobile,
        OffsetDateTime assignedAt) {
}
