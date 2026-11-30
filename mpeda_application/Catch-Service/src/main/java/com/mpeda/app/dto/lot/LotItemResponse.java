package com.mpeda.app.dto.lot;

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
public class LotItemResponse {
    private UUID id;
    private UUID lotId;
    private UUID catchId;
    private BigDecimal quantity;
}