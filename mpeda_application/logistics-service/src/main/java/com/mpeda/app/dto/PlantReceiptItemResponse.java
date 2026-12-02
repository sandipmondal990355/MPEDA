package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Per-lot received quantity line item in a plant receipt response")
public record PlantReceiptItemResponse(
        @Schema(description = "Unique identifier of the plant receipt line item", example = "99999999-9999-9999-9999-999999999999")
        UUID id,

        @Schema(description = "UUID of the received traceability lot", example = "44444444-4444-4444-4444-444444444444")
        UUID lotId,

        @Schema(description = "Quantity received for this lot", example = "248.750")
        BigDecimal receivedQuantity) {
}
