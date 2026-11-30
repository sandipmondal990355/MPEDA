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
public class GpsPointResponse {

    public GpsPointResponse() {
    }

    public GpsPointResponse(UUID id, UUID haulId, BigDecimal latitude, BigDecimal longitude, OffsetDateTime capturedAt, BigDecimal accuracyMeters) {
        this.id = id;
        this.haulId = haulId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.capturedAt = capturedAt;
        this.accuracyMeters = accuracyMeters;
    }

    private UUID id;
    private UUID haulId;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private OffsetDateTime capturedAt;
    private BigDecimal accuracyMeters;
}