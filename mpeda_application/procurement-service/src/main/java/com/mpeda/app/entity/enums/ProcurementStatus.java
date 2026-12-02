package com.mpeda.app.entity.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Lifecycle status of a seafood procurement order: DRAFT, RESERVED, CONFIRMED, CANCELLED, CLOSED")
public enum ProcurementStatus {
    DRAFT,
    RESERVED,
    CONFIRMED,
    CANCELLED,
    CLOSED
}
