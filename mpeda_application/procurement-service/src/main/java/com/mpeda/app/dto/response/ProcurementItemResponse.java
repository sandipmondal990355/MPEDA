package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Procurement item details")
public class ProcurementItemResponse {

    @Schema(description = "Item ID")
    private UUID id;

    @Schema(description = "Procurement reference ID")
    private UUID procurementId;

    @Schema(description = "Catch service lot ID")
    private UUID lotId;

    @Schema(description = "Purchased quantity")
    private BigDecimal quantity;

    @Schema(description = "Quantity unit")
    private String unit;
}
