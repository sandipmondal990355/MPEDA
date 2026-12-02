package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "Processing plant receipt recorded upon receiving an ARRIVED shipment")
public record PlantReceiptResponse(
        @Schema(description = "Unique identifier of the plant receipt", example = "88888888-8888-8888-8888-888888888888")
        UUID id,

        @Schema(description = "UUID of the associated shipment", example = "55555555-5555-5555-5555-555555555555")
        UUID shipmentId,

        @Schema(description = "Timestamp when the shipment was received at the plant", example = "2026-05-01T15:30:00Z")
        OffsetDateTime receivedAt,

        @Schema(description = "Total quantity received at the plant", example = "248.750")
        BigDecimal receivedQuantity,

        @Schema(description = "Unit of measurement", example = "KG")
        String unit,

        @Schema(description = "Weighbridge or quality inspection remarks (nullable)", example = "Ice intact; minor moisture loss of 1.75 kg")
        String remarks,

        @Schema(description = "Receipt status", example = "RECEIVED")
        String status,

        @ArraySchema(
                schema = @Schema(implementation = PlantReceiptItemResponse.class),
                arraySchema = @Schema(description = "Per-lot received quantity breakdown (empty list if not itemized)")
        )
        List<PlantReceiptItemResponse> items) {
}
