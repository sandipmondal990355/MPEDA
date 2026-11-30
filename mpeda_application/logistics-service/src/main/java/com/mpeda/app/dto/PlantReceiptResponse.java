package com.mpeda.app.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record PlantReceiptResponse(
        UUID id,
        UUID shipmentId,
        OffsetDateTime receivedAt,
        BigDecimal receivedQuantity,
        String unit,
        String remarks,
        String status,
        List<PlantReceiptItemResponse> items) {
}
