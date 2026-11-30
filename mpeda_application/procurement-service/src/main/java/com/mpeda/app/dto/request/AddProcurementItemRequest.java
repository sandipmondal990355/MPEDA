package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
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
@Schema(description = "Request payload to add an item to an existing procurement")
public class AddProcurementItemRequest {

    @NotNull(message = "lotId is required")
    @Schema(description = "Catch service lot ID reference", requiredMode = Schema.RequiredMode.REQUIRED)
    private UUID lotId;

    @NotNull(message = "quantity is required")
    @DecimalMin(value = "0.001", message = "quantity must be greater than 0")
    @Schema(description = "Purchased quantity", example = "250.000", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal quantity;

    @Builder.Default
    @Schema(description = "Unit of measurement", example = "KG", defaultValue = "KG")
    private String unit = "KG";
}
