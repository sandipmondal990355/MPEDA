package com.mpeda.app.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PlantReceiptItemResponse(UUID id, UUID lotId, BigDecimal receivedQuantity) {
}
