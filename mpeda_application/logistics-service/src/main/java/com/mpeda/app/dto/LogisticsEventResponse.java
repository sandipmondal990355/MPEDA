package com.mpeda.app.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record LogisticsEventResponse(
        UUID id,
        UUID shipmentId,
        String eventType,
        OffsetDateTime eventAt,
        BigDecimal latitude,
        BigDecimal longitude,
        @JsonRawValue String payload) {
}
