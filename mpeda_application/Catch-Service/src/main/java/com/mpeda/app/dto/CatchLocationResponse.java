package com.mpeda.app.dto;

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
public class CatchLocationResponse {

    private UUID id;
    private UUID catchId;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private OffsetDateTime capturedAt;
}
