package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Stakeholder roles for Role-Based Access Control (RBAC) in the MPEDA traceability platform.
 */
@Schema(
        description = "Stakeholder roles for Role-Based Access Control (RBAC) in the MPEDA traceability platform. "
                + "Allowed values: VESSEL_OPERATOR, AGENT, EXPORTER, PROCESSING_UNIT, MPEDA_OFFICER.",
        example = "MPEDA_OFFICER"
)
public enum StakeholderType {
    VESSEL_OPERATOR,
    AGENT,
    EXPORTER,
    PROCESSING_UNIT,
    MPEDA_OFFICER;

    public static final String ROLE_PREFIX = "ROLE_";

    /**
     * Returns the Spring Security authority name with 'ROLE_' prefix.
     */
    public String getAuthority() {
        return ROLE_PREFIX + this.name();
    }

    /**
     * Parses a string role/authority into StakeholderType (case-insensitive, strips 'ROLE_' prefix if present).
     */
    public static StakeholderType fromString(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }
        String normalized = role.trim();
        if (normalized.startsWith(ROLE_PREFIX)) {
            normalized = normalized.substring(ROLE_PREFIX.length());
        }
        for (StakeholderType type : values()) {
            if (type.name().equalsIgnoreCase(normalized)) {
                return type;
            }
        }
        return null;
    }
}
