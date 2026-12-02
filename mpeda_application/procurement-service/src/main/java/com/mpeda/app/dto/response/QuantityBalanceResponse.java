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
@Schema(description = "Live quantity balance breakdown for a source catch lot")
public class QuantityBalanceResponse {

    @Schema(description = "Quantity balance record UUID", example = "99999999-9999-9999-9999-999999999999")
    private UUID id;

    @Schema(description = "Source catch lot UUID", example = "33333333-3333-3333-3333-333333333333")
    private UUID sourceLotId;

    @Schema(description = "Total initialized quantity for the lot", example = "1000.000")
    private BigDecimal totalQuantity;

    @Schema(description = "Currently reserved quantity pending confirmation", example = "100.000")
    private BigDecimal reservedQuantity;

    @Schema(description = "Confirmed allocated quantity", example = "250.000")
    private BigDecimal allocatedQuantity;

    @Schema(description = "Currently available unreserved quantity", example = "650.000")
    private BigDecimal availableQuantity;

    @Schema(description = "Last balance update timestamp", example = "2026-06-15T10:30:00Z")
    private OffsetDateTime updatedAt;
}
