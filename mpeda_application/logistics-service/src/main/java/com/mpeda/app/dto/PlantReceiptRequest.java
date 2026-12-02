package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Request payload for recording a processing plant receipt for an ARRIVED shipment")
public record PlantReceiptRequest(
        @Schema(description = "* [REQUIRED] Timestamp when the shipment was received at the processing plant (must not be before arrivedAt)",
                example = "2026-05-01T15:30:00Z",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull OffsetDateTime receivedAt,

        @Schema(description = "* [REQUIRED] Total quantity received at the plant (>= 0, up to 11 integer digits and 3 decimal places)",
                example = "248.750",
                minimum = "0",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull @DecimalMin("0") @Digits(integer = 11, fraction = 3) BigDecimal receivedQuantity,

        @Schema(description = "[OPTIONAL] Unit of measurement (max 20 characters; defaults to 'KG' if omitted or blank, normalized to uppercase)",
                example = "KG",
                defaultValue = "KG",
                maxLength = 20,
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Size(max = 20) String unit,

        @Schema(description = "[OPTIONAL] Weighbridge or quality inspection remarks (max 1000 characters)",
                example = "Ice intact; minor moisture loss of 1.75 kg",
                maxLength = 1000,
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Size(max = 1000) String remarks,

        @ArraySchema(
                schema = @Schema(implementation = PlantReceiptItemRequest.class),
                arraySchema = @Schema(
                        description = "[OPTIONAL] Per-lot breakdown of received quantities. When supplied, every lotId must belong to the shipment (no duplicates) and item quantities must sum to receivedQuantity.",
                        requiredMode = Schema.RequiredMode.NOT_REQUIRED
                )
        )
        @Valid List<PlantReceiptItemRequest> items) {
}
