package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Quantity balance details for a source lot")
public class QuantityBalanceResponse {

    @Schema(description = "Balance ID")
    private UUID id;

    @Schema(description = "Source lot reference ID")
    private UUID sourceLotId;

    @Schema(description = "Total original quantity")
    private BigDecimal totalQuantity;

    @Schema(description = "Currently reserved quantity")
    private BigDecimal reservedQuantity;

    @Schema(description = "Confirmed allocated quantity")
    private BigDecimal allocatedQuantity;

    @Schema(description = "Currently available unreserved quantity")
    private BigDecimal availableQuantity;

    @Schema(description = "Last update timestamp")
    private OffsetDateTime updatedAt;
}
