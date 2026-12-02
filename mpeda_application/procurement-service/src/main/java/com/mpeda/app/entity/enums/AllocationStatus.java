package com.mpeda.app.entity.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Lifecycle status of a catch lot quantity allocation: RESERVED (held pending confirmation), CONFIRMED (finalized), RELEASED (returned to available inventory)")
public enum AllocationStatus {
    RESERVED,
    CONFIRMED,
    RELEASED
}
