package com.mpeda.app.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Immutable logistics audit trail event recorded during a shipment's lifecycle")
public record LogisticsEventResponse(
        @Schema(description = "Unique identifier of the logistics event", example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
        UUID id,

        @Schema(description = "UUID of the associated shipment", example = "55555555-5555-5555-5555-555555555555")
        UUID shipmentId,

        @Schema(description = "Logistics event type code",
                example = "DISPATCHED",
                allowableValues = {"SHIPMENT_CREATED", "VEHICLE_ASSIGNED", "ITEM_ADDED", "DISPATCHED", "ARRIVED", "PLANT_RECEIVED"})
        String eventType,

        @Schema(description = "Timestamp when the event occurred", example = "2026-05-01T09:15:00Z")
        OffsetDateTime eventAt,

        @Schema(description = "GPS latitude associated with the event (nullable)", example = "9.9312328")
        BigDecimal latitude,

        @Schema(description = "GPS longitude associated with the event (nullable)", example = "76.2673041")
        BigDecimal longitude,

        @Schema(description = "Raw JSON event metadata payload", example = "{\"shipmentNo\":\"SHP-20260501-000001\"}")
        @JsonRawValue String payload) {
}
