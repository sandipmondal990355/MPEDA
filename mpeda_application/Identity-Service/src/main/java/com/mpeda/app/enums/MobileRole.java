package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Roles assigned to mobile application users in the MPEDA traceability platform.
 */
@Schema(description = "Roles assigned to mobile application users in the MPEDA traceability platform (VESSEL_OPERATOR, CAPTAIN, AGENT, PROCESSING_UNIT, EXPORTER)")
public enum MobileRole {
    VESSEL_OPERATOR,
    CAPTAIN,
    AGENT,
    PROCESSING_UNIT,
    EXPORTER
}
