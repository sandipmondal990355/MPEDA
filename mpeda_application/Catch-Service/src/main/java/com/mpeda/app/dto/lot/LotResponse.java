package com.mpeda.app.dto.lot;

import com.mpeda.app.enums.LotStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LotResponse {
    private UUID id;
    private String lotNo;
    private UUID landingId;
    private BigDecimal quantity;
    private String unit;
    private LotStatus status;
    private OffsetDateTime createdAt;
    private List<LotItemResponse> items;
}