package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Line item representing a traceability lot loaded onto a shipment")
public record ShipmentItemResponse(
        @Schema(description = "Unique identifier of the shipment item", example = "77777777-7777-7777-7777-777777777777")
        UUID id,

        @Schema(description = "UUID of the associated shipment", example = "55555555-5555-5555-5555-555555555555")
        UUID shipmentId,

        @Schema(description = "UUID of the traceability lot", example = "44444444-4444-4444-4444-444444444444")
        UUID lotId,

        @Schema(description = "Loaded quantity of the lot", example = "250.500")
        BigDecimal quantity,

        @Schema(description = "Unit of measurement", example = "KG")
        String unit) {
}
