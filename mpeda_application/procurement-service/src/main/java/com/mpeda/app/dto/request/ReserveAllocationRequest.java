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
@Schema(description = "Request payload to atomically reserve inventory quantity for a buyer")
public class ReserveAllocationRequest {

    @NotNull(message = "sourceLotId is required")
    @Schema(description = "Source catch lot ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private UUID sourceLotId;

    @NotNull(message = "buyerId is required")
    @Schema(description = "Buyer/exporter reference UUID", requiredMode = Schema.RequiredMode.REQUIRED)
    private UUID buyerId;

    @NotNull(message = "quantity is required")
    @DecimalMin(value = "0.001", message = "quantity must be greater than 0")
    @Schema(description = "Reserved quantity", example = "100.000", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal quantity;

    @Builder.Default
    @Schema(description = "Quantity unit", example = "KG", defaultValue = "KG")
    private String unit = "KG";

    @NotBlank(message = "idempotencyKey is required")
    @Schema(description = "Unique client-generated idempotency key to prevent double reservations", example = "res-uuid-12345", requiredMode = Schema.RequiredMode.REQUIRED)
    private String idempotencyKey;
}
