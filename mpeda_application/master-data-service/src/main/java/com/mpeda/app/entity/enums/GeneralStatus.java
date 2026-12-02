package com.mpeda.app.entity.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "General operational lifecycle status for master data records (ACTIVE, INACTIVE)")
public enum GeneralStatus {
    ACTIVE,
    INACTIVE
}
