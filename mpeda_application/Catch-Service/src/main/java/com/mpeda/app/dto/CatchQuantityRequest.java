package com.mpeda.app.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CatchQuantityRequest {
    @NotNull
    private UUID catchId;

    @NotNull @DecimalMin("0.001") @Digits(integer = 11, fraction = 3)
    private BigDecimal quantity;

    /** Defaults to KG; must match the catch/lot unit. */
    @Size(max = 20)
    private String unit;
}
