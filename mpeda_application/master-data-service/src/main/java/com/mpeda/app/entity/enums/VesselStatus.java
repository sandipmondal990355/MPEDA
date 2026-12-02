package com.mpeda.app.entity.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Operational and compliance status for fishing vessels (ACTIVE, INACTIVE, SUSPENDED, REJECT)")
public enum VesselStatus {
    ACTIVE,
    INACTIVE,
    SUSPENDED,
    REJECT
}
