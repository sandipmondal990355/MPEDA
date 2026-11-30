package com.mpeda.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** {@code vehicle} and {@code items} are omitted from search results and included everywhere else. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ShipmentResponse(
        UUID id,
        String shipmentNo,
        UUID sourceLocationId,
        UUID destinationPlantId,
        OffsetDateTime plannedAt,
        OffsetDateTime dispatchedAt,
        OffsetDateTime arrivedAt,
        String status,
        OffsetDateTime createdAt,
        ShipmentVehicleResponse vehicle,
        List<ShipmentItemResponse> items) {
}
