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
@Schema(description = "Request payload to add a catch lot line item to an existing active procurement. Fields marked with * are mandatory.")
public class AddProcurementItemRequest {

    @NotNull(message = "lotId is required")
    @Schema(description = "* [REQUIRED] Catch service source lot UUID", requiredMode = Schema.RequiredMode.REQUIRED, example = "33333333-3333-3333-3333-333333333333")
    private UUID lotId;

    @NotNull(message = "quantity is required")
    @DecimalMin(value = "0.001", message = "quantity must be greater than 0")
    @Schema(description = "* [REQUIRED] Purchased quantity (must be >= 0.001)", requiredMode = Schema.RequiredMode.REQUIRED, example = "250.000")
    private BigDecimal quantity;

    @Builder.Default
    @Schema(description = "[OPTIONAL] Unit of measurement (defaults to KG if omitted)", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "KG", defaultValue = "KG")
    private String unit = "KG";
}
