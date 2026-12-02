package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Per-lot received quantity line item within a plant receipt")
public record PlantReceiptItemRequest(
        @Schema(description = "* [REQUIRED] UUID of the lot belonging to the shipment",
                example = "44444444-4444-4444-4444-444444444444",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull UUID lotId,

        @Schema(description = "* [REQUIRED] Quantity received for this lot (>= 0, up to 11 integer digits and 3 decimal places)",
                example = "248.750",
                minimum = "0",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull @DecimalMin("0") @Digits(integer = 11, fraction = 3) BigDecimal receivedQuantity) {
}
