package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Transportation assignment status (ASSIGNED, RECEIVED, CANCELED)")
public enum TransportationStatus {
    ASSIGNED,
    RECEIVED,
    CANCELED
}
