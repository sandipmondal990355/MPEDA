package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        description = "Lifecycle status of a catch procurement/variance record: RESERVED (locked for 30 minutes pending confirmation), CONFIRMED (finalized), CANCELLED (released/expired).",
        enumAsRef = true
)
public enum ProcurementStatus {
    RESERVED,
    CONFIRMED,
    CANCELLED
}
