package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Catch quantity allocation payload used when adding an item to a landing or allocating catch stock to a lot.")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CatchQuantityRequest {
    @Schema(
            description = "* [REQUIRED] UUID of the catch record to allocate",
            example = "55555555-5555-5555-5555-555555555555",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID catchId;

    @Schema(
            description = "* [REQUIRED] Quantity allocated from the catch (minimum 0.001, up to 11 integer digits and 3 fractional digits)",
            example = "125.500",
            minimum = "0.001",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull @DecimalMin("0.001") @Digits(integer = 11, fraction = 3)
    private BigDecimal quantity;

    /** Defaults to KG; must match the catch/lot unit. */
    @Schema(
            description = "[OPTIONAL] Measurement unit (defaults to KG when blank; must match the catch/lot unit; max 20 chars)",
            example = "KG",
            defaultValue = "KG",
            maxLength = 20,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 20)
    private String unit;
}
