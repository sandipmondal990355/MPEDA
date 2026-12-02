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
@Schema(description = "Procurement line item details")
public class ProcurementItemResponse {

    @Schema(description = "Procurement item UUID", example = "66666666-6666-6666-6666-666666666666")
    private UUID id;

    @Schema(description = "Parent procurement order UUID", example = "77777777-7777-7777-7777-777777777777")
    private UUID procurementId;

    @Schema(description = "Catch service source lot UUID", example = "33333333-3333-3333-3333-333333333333")
    private UUID lotId;

    @Schema(description = "Purchased quantity", example = "500.000")
    private BigDecimal quantity;

    @Schema(description = "Unit of measurement", example = "KG")
    private String unit;
}
