package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload to atomically reserve catch lot inventory quantity for a buyer. Fields marked with * are mandatory.")
public class ReserveAllocationRequest {

    @NotNull(message = "sourceLotId is required")
    @Schema(description = "* [REQUIRED] Source catch lot UUID", requiredMode = Schema.RequiredMode.REQUIRED, example = "33333333-3333-3333-3333-333333333333")
    private UUID sourceLotId;

    @NotNull(message = "buyerId is required")
    @Schema(description = "* [REQUIRED] Buyer / exporter stakeholder UUID", requiredMode = Schema.RequiredMode.REQUIRED, example = "22222222-2222-2222-2222-222222222222")
    private UUID buyerId;

    @NotNull(message = "quantity is required")
    @DecimalMin(value = "0.001", message = "quantity must be greater than 0")
    @Schema(description = "* [REQUIRED] Quantity to reserve (must be >= 0.001)", requiredMode = Schema.RequiredMode.REQUIRED, example = "100.000")
    private BigDecimal quantity;

    @Builder.Default
    @Schema(description = "[OPTIONAL] Unit of measurement (defaults to KG if omitted)", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "KG", defaultValue = "KG")
    private String unit = "KG";

    @NotBlank(message = "idempotencyKey is required")
    @Schema(description = "* [REQUIRED] Unique client-generated idempotency key to prevent duplicate reservations", requiredMode = Schema.RequiredMode.REQUIRED, example = "res-lot3333-20260615-001")
    private String idempotencyKey;
}
