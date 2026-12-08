package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Locale;

@Schema(
        description = "Lifecycle status of a catch procurement/variance record: role-specific *_RESERVED (e.g., AGENT_RESERVED, EXPORTER_RESERVED) or RESERVED (locked for 30 minutes pending confirmation), CONFIRMED (finalized), CANCELLED (stored in procurement_cancellations).",
        enumAsRef = true
)
public enum ProcurementStatus {
    RESERVED,
    AGENT_RESERVED,
    EXPORTER_RESERVED,
    VESSEL_OPERATOR_RESERVED,
    CAPTAIN_RESERVED,
    PROCESSING_UNIT_RESERVED,
    MPEDA_OFFICER_RESERVED,
    OPERATOR_RESERVED,
    ADMIN_RESERVED,
    SUPER_ADMIN_RESERVED,
    CONFIRMED,
    CANCELLED;

    private static final String RESERVED_SUFFIX = "_RESERVED";

    /**
     * Returns true if the given status represents an active reservation lock
     * (either {@code RESERVED} or any role-prefixed {@code <ROLE>_RESERVED}).
     */
    public static boolean isReservedStatus(String status) {
        if (status == null || status.isBlank()) {
            return false;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        return RESERVED.name().equals(normalized) || normalized.endsWith(RESERVED_SUFFIX);
    }

    /**
     * Resolves the role-specific reserved status (e.g., {@code AGENT} -> {@code AGENT_RESERVED}).
     * Falls back to {@code RESERVED} when no role is available.
     */
    public static String reservedStatusForRole(String role) {
        if (role == null || role.isBlank()) {
            return RESERVED.name();
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith(StakeholderType.ROLE_PREFIX)) {
            normalized = normalized.substring(StakeholderType.ROLE_PREFIX.length());
        }
        if (normalized.isBlank()) {
            return RESERVED.name();
        }
        if (normalized.equals(RESERVED.name()) || normalized.endsWith(RESERVED_SUFFIX)) {
            return normalized;
        }
        return normalized + RESERVED_SUFFIX;
    }

    /**
     * Returns true if the status string is a valid procurement status.
     */
    public static boolean isValidStatus(String status) {
        if (status == null || status.isBlank()) {
            return false;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        return isReservedStatus(normalized)
                || CONFIRMED.name().equals(normalized)
                || CANCELLED.name().equals(normalized);
    }
}
