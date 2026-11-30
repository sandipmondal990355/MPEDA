package com.mpeda.app.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * {@code items} is an optional per-lot breakdown; when supplied, every lot must belong to the shipment
 * and the quantities must add up to {@code receivedQuantity}.
 */
public record PlantReceiptRequest(
        @NotNull OffsetDateTime receivedAt,
        @NotNull @DecimalMin("0") @Digits(integer = 11, fraction = 3) BigDecimal receivedQuantity,
        @Size(max = 20) String unit,
        @Size(max = 1000) String remarks,
        @Valid List<PlantReceiptItemRequest> items) {
}
