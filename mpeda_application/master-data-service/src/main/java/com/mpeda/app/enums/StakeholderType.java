package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Locale;
import java.util.Optional;

/**
 * Unified stakeholder and portal roles for Role-Based Access Control (RBAC)
 * in the MPEDA traceability platform, covering both {@link MobileRole} and {@link WebRole}.
 */
@Schema(description = "Unified stakeholder and portal RBAC role covering both MobileRole and WebRole")
public enum StakeholderType {
    SUPER_ADMIN,
    ADMIN,
    VESSEL_OPERATOR,
    CAPTAIN,
    AGENT,
    EXPORTER,
    PROCESSING_UNIT,
    MPEDA_OFFICER,
    OPERATOR;

    public static final String ROLE_PREFIX = "ROLE_";

    /**
     * Returns the Spring Security authority name with 'ROLE_' prefix.
     */
    public String getAuthority() {
        return ROLE_PREFIX + this.name();
    }

    /**
     * Returns true if this role is valid for mobile application users ({@link MobileRole}).
     */
    public boolean isMobileRole() {
        return toMobileRole().isPresent();
    }

    /**
     * Returns true if this role is valid for web portal users ({@link WebRole}).
     */
    public boolean isWebRole() {
        return toWebRole().isPresent();
    }

    /**
     * Converts this role to {@link MobileRole} if it belongs to the mobile role set.
     */
    public Optional<MobileRole> toMobileRole() {
        return switch (this) {
            case SUPER_ADMIN -> Optional.of(MobileRole.SUPER_ADMIN);
            case ADMIN -> Optional.of(MobileRole.ADMIN);
            case VESSEL_OPERATOR -> Optional.of(MobileRole.VESSEL_OPERATOR);
            case CAPTAIN -> Optional.of(MobileRole.CAPTAIN);
            case AGENT -> Optional.of(MobileRole.AGENT);
            case EXPORTER -> Optional.of(MobileRole.EXPORTER);
            case PROCESSING_UNIT -> Optional.of(MobileRole.PROCESSING_UNIT);
            default -> Optional.empty();
        };
    }

    /**
     * Converts this role to {@link WebRole} if it belongs to the web role set.
     */
    public Optional<WebRole> toWebRole() {
        return switch (this) {
            case SUPER_ADMIN -> Optional.of(WebRole.SUPER_ADMIN);
            case MPEDA_OFFICER -> Optional.of(WebRole.MPEDA_OFFICER);
            case OPERATOR -> Optional.of(WebRole.OPERATOR);
            default -> Optional.empty();
        };
    }

    /**
     * Maps a {@link MobileRole} to its corresponding {@link StakeholderType}.
     */
    public static StakeholderType fromMobileRole(MobileRole role) {
        if (role == null) {
            return null;
        }
        return valueOf(role.name());
    }

    /**
     * Maps a {@link WebRole} to its corresponding {@link StakeholderType}.
     */
    public static StakeholderType fromWebRole(WebRole role) {
        if (role == null) {
            return null;
        }
        return valueOf(role.name());
    }

    /**
     * Parses a string role/authority into StakeholderType (case-insensitive, strips 'ROLE_' prefix if present).
     */
    public static StakeholderType fromString(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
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
