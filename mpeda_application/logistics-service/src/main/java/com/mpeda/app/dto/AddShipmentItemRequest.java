package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Request payload for adding a catch/product lot item to a CREATED shipment")
public record AddShipmentItemRequest(
        @Schema(description = "* [REQUIRED] UUID of the traceability lot being shipped (must be unique per shipment)",
                example = "44444444-4444-4444-4444-444444444444",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull UUID lotId,

        @Schema(description = "* [REQUIRED] Quantity of the lot being loaded (must be > 0, up to 11 integer digits and 3 decimal places)",
                example = "250.500",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 11, fraction = 3) BigDecimal quantity,

        @Schema(description = "[OPTIONAL] Unit of measurement (max 20 characters; defaults to 'KG' if omitted or blank, normalized to uppercase)",
                example = "KG",
                defaultValue = "KG",
                maxLength = 20,
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Size(max = 20) String unit) {
}
