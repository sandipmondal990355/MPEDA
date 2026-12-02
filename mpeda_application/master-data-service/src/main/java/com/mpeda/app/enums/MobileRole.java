package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Roles assigned to mobile application users in the MPEDA traceability platform.
 */
@Schema(description = "Roles assigned to mobile application users in the MPEDA traceability platform")
public enum MobileRole {
    SUPER_ADMIN,
    ADMIN,
    VESSEL_OPERATOR,
    CAPTAIN,
    AGENT,
    EXPORTER,
    PROCESSING_UNIT
}
