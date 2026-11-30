package com.mpeda.app.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ShipmentItemResponse(
        UUID id,
        UUID shipmentId,
        UUID lotId,
        BigDecimal quantity,
        String unit) {
}
