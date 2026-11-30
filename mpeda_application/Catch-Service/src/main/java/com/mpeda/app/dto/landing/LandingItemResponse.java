package com.mpeda.app.dto.landing;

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
public class LandingItemResponse {
    private UUID id;
    private UUID landingId;
    private UUID catchId;
    private BigDecimal quantity;
    private String unit;
}
