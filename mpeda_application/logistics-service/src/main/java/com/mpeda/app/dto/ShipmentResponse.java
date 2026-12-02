package com.mpeda.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** {@code vehicle} and {@code items} are omitted from search results and included everywhere else. */
@Schema(description = "Shipment details response. 'vehicle' and 'items' are omitted from paginated search results and included in single-shipment and lifecycle action responses.")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ShipmentResponse(
        @Schema(description = "Unique identifier of the shipment", example = "55555555-5555-5555-5555-555555555555")
        UUID id,

        @Schema(description = "System-generated shipment number", example = "SHP-20260501-000001")
        String shipmentNo,

        @Schema(description = "UUID of the source landing centre / origin location", example = "11111111-1111-1111-1111-111111111111")
        UUID sourceLocationId,

        @Schema(description = "UUID of the destination processing plant", example = "22222222-2222-2222-2222-222222222222")
        UUID destinationPlantId,

        @Schema(description = "Planned dispatch timestamp", example = "2026-05-01T08:30:00Z")
        OffsetDateTime plannedAt,

        @Schema(description = "Actual dispatch timestamp (null until dispatched)", example = "2026-05-01T09:15:00Z")
        OffsetDateTime dispatchedAt,

        @Schema(description = "Actual arrival timestamp (null until arrived)", example = "2026-05-01T14:45:00Z")
        OffsetDateTime arrivedAt,

        @Schema(description = "Current shipment lifecycle status",
                example = "CREATED",
                allowableValues = {"CREATED", "DISPATCHED", "IN_TRANSIT", "ARRIVED", "RECEIVED", "CANCELLED"})
        String status,

        @Schema(description = "Timestamp when the shipment record was created", example = "2026-05-01T07:00:00Z")
        OffsetDateTime createdAt,

        @Schema(description = "Latest assigned vehicle and driver details (omitted in search results; null if no vehicle assigned)")
        ShipmentVehicleResponse vehicle,

        @ArraySchema(
                schema = @Schema(implementation = ShipmentItemResponse.class),
                arraySchema = @Schema(description = "List of lot items included in this shipment (omitted in search results)")
        )
        List<ShipmentItemResponse> items) {
}
