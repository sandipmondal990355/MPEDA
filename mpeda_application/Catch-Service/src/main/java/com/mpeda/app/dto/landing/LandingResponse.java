package com.mpeda.app.dto.landing;

import com.mpeda.app.enums.LandingStatus;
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
public class LandingResponse {
    private UUID id;
    private UUID tripId;
    private UUID landingCentreId;
    private OffsetDateTime landedAt;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private LandingStatus status;
    private List<LandingItemResponse> items;
}