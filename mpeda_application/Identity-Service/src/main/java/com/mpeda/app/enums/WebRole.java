package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Roles assigned to web portal users in the MPEDA traceability platform.
 */
@Schema(description = "Roles assigned to web portal users in the MPEDA traceability platform (SUPER_ADMIN, MPEDA_OFFICER, OPERATOR, EXPORTER)")
public enum WebRole {
    SUPER_ADMIN,
    MPEDA_OFFICER,
    OPERATOR,
    EXPORTER
}
