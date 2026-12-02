package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Operational status of a fishing haul: OPEN (currently active haul), CLOSED (haul completed)")
public enum HaulStatus {

    OPEN,
    CLOSED

}
