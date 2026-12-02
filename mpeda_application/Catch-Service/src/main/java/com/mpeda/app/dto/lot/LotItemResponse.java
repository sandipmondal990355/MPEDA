package com.mpeda.app.dto.lot;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Individual catch allocation line item within a commercial lot.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LotItemResponse {
    @Schema(description = "Unique lot item UUID", example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    private UUID id;

    @Schema(description = "Parent lot UUID", example = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb")
    private UUID lotId;

    @Schema(description = "Source catch record UUID", example = "55555555-5555-5555-5555-555555555555")
    private UUID catchId;

    @Schema(description = "Quantity allocated from this catch into the lot", example = "200.000")
    private BigDecimal quantity;
}