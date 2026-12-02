package com.mpeda.app.entity.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Operational lifecycle status for fishing hauls (OPEN, CLOSED)")
public enum HaulStatus {
    OPEN,
    CLOSED
}
