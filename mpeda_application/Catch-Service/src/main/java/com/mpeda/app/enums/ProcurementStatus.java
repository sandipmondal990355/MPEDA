package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Locale;

@Schema(
        description = "Lifecycle status of a catch procurement/variance record: role-specific *_RESERVED (e.g., AGENT_RESERVED) or RESERVED (locked for 30 minutes), role-specific *_CONFIRMED (e.g., AGENT_CONFIRMED) or CONFIRMED (finalized, lock removed), CANCELLED (stored in procurement_cancellations).",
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
    AGENT_CONFIRMED,
    EXPORTER_CONFIRMED,
    VESSEL_OPERATOR_CONFIRMED,
    CAPTAIN_CONFIRMED,
    PROCESSING_UNIT_CONFIRMED,
    MPEDA_OFFICER_CONFIRMED,
    OPERATOR_CONFIRMED,
    ADMIN_CONFIRMED,
    SUPER_ADMIN_CONFIRMED,
    CANCELLED;

    private static final String RESERVED_SUFFIX = "_RESERVED";
    private static final String CONFIRMED_SUFFIX = "_CONFIRMED";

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
     * Returns true if the given status represents a confirmed procurement
     * (either {@code CONFIRMED} or any role-prefixed {@code <ROLE>_CONFIRMED}).
     */
    public static boolean isConfirmedStatus(String status) {
        if (status == null || status.isBlank()) {
            return false;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        return CONFIRMED.name().equals(normalized) || normalized.endsWith(CONFIRMED_SUFFIX);
    }

    /**
     * Resolves the role-specific reserved status (e.g., {@code AGENT} -> {@code AGENT_RESERVED}).
     * Falls back to {@code RESERVED} when no role is available.
     */
    public static String reservedStatusForRole(String role) {
        String normalized = normalizeRole(role);
        if (normalized == null) {
            return RESERVED.name();
        }
        if (normalized.equals(RESERVED.name()) || normalized.endsWith(RESERVED_SUFFIX)) {
            return normalized;
        }
        if (normalized.endsWith(CONFIRMED_SUFFIX)) {
            normalized = normalized.substring(0, normalized.length() - CONFIRMED_SUFFIX.length());
        }
        return normalized.isBlank() ? RESERVED.name() : normalized + RESERVED_SUFFIX;
    }

    /**
     * Resolves the role-specific confirmed status (e.g., {@code AGENT} -> {@code AGENT_CONFIRMED}).
     * Falls back to {@code CONFIRMED} when no role is available.
     */
    public static String confirmedStatusForRole(String role) {
        String normalized = normalizeRole(role);
        if (normalized == null) {
            return CONFIRMED.name();
        }
        if (normalized.equals(CONFIRMED.name()) || normalized.endsWith(CONFIRMED_SUFFIX)) {
            return normalized;
        }
        if (normalized.endsWith(RESERVED_SUFFIX)) {
            normalized = normalized.substring(0, normalized.length() - RESERVED_SUFFIX.length());
        }
        return normalized.isBlank() ? CONFIRMED.name() : normalized + CONFIRMED_SUFFIX;
    }

    /**
     * Resolves a confirmed status from a JWT role when available, or by converting an existing
     * {@code <ROLE>_RESERVED} status into {@code <ROLE>_CONFIRMED}.
     */
    public static String toConfirmedFromReserved(String existingStatus, String jwtRole) {
        String normalizedJwtRole = normalizeRole(jwtRole);
        if (normalizedJwtRole != null) {
            return confirmedStatusForRole(normalizedJwtRole);
        }
        if (existingStatus != null && !existingStatus.isBlank()) {
            String upper = existingStatus.trim().toUpperCase(Locale.ROOT);
            if (upper.endsWith(RESERVED_SUFFIX)) {
                String prefix = upper.substring(0, upper.length() - RESERVED_SUFFIX.length());
                if (!prefix.isBlank()) {
                    return prefix + CONFIRMED_SUFFIX;
                }
            }
        }
        return CONFIRMED.name();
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
                || isConfirmedStatus(normalized)
                || CANCELLED.name().equals(normalized);
    }

    private static String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith(StakeholderType.ROLE_PREFIX)) {
            normalized = normalized.substring(StakeholderType.ROLE_PREFIX.length());
        }
        return normalized.isBlank() ? null : normalized;
    }
}
