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
@Schema(description = "Request payload to initialize lot quantity balance")
public class InitializeBalanceRequest {

    @NotNull(message = "sourceLotId is required")
    @Schema(description = "Source lot ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private UUID sourceLotId;

    @NotNull(message = "totalQuantity is required")
    @DecimalMin(value = "0.000", message = "totalQuantity must be non-negative")
    @Schema(description = "Initial total quantity available for the lot", example = "1000.000", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal totalQuantity;
}
