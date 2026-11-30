package com.mpeda.app.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record PlantReceiptItemRequest(
        @NotNull UUID lotId,
        @NotNull @DecimalMin("0") @Digits(integer = 11, fraction = 3) BigDecimal receivedQuantity) {
}
