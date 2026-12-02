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
@Schema(description = "Request payload to initialize the available quantity balance for a source catch lot. Fields marked with * are mandatory.")
public class InitializeBalanceRequest {

    @NotNull(message = "sourceLotId is required")
    @Schema(description = "* [REQUIRED] Catch service source lot UUID", requiredMode = Schema.RequiredMode.REQUIRED, example = "33333333-3333-3333-3333-333333333333")
    private UUID sourceLotId;

    @NotNull(message = "totalQuantity is required")
    @DecimalMin(value = "0.000", message = "totalQuantity must be non-negative")
    @Schema(description = "* [REQUIRED] Initial total quantity available for the lot (must be >= 0.000)", requiredMode = Schema.RequiredMode.REQUIRED, example = "1000.000")
    private BigDecimal totalQuantity;
}
