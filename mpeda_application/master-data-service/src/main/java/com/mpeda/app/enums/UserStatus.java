package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Lifecycle statuses for user accounts in the MPEDA traceability platform.
 */
@Schema(description = "Lifecycle statuses for user accounts in the MPEDA traceability platform (PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE)")
public enum UserStatus {
    PENDING,
    ACTIVE,
    REJECTED,
    BLOCKED,
    INACTIVE
}
