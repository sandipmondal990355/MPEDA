package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Locale;
import java.util.UUID;

@Schema(
        description = "Lifecycle status of a catch procurement/variance record: role-specific *_RESERVED (e.g., AGENT_RESERVED) or RESERVED (locked for 30 minutes), role-specific *_PENDING_APPROVAL (e.g., VESSEL_OWNER_PENDING_APPROVAL, AGENT_PENDING_APPROVAL) or PENDING_APPROVAL, role-specific *_CONFIRMED (e.g., AGENT_CONFIRMED) or CONFIRMED (finalized, lock removed), CANCELLED (stored in procurement_cancellations).",
        enumAsRef = true
)
public enum ProcurementStatus {
    RESERVED,
    AGENT_RESERVED,
    EXPORTER_RESERVED,
    VESSEL_OPERATOR_RESERVED,
    VESSEL_OWNER_RESERVED,
    CAPTAIN_RESERVED,
    PROCESSING_UNIT_RESERVED,
    MPEDA_OFFICER_RESERVED,
    OPERATOR_RESERVED,
    ADMIN_RESERVED,
    SUPER_ADMIN_RESERVED,
    PENDING_APPROVAL,
    VESSEL_OPERATOR_PENDING_APPROVAL,
    VESSEL_OWNER_PENDING_APPROVAL,
    CAPTAIN_PENDING_APPROVAL,
    AGENT_PENDING_APPROVAL,
    EXPORTER_PENDING_APPROVAL,
    PROCESSING_UNIT_PENDING_APPROVAL,
    MPEDA_OFFICER_PENDING_APPROVAL,
    OPERATOR_PENDING_APPROVAL,
    ADMIN_PENDING_APPROVAL,
    SUPER_ADMIN_PENDING_APPROVAL,
    CONFIRMED,
    AGENT_CONFIRMED,
    EXPORTER_CONFIRMED,
    VESSEL_OPERATOR_CONFIRMED,
    VESSEL_OWNER_CONFIRMED,
    CAPTAIN_CONFIRMED,
    PROCESSING_UNIT_CONFIRMED,
    MPEDA_OFFICER_CONFIRMED,
    OPERATOR_CONFIRMED,
    ADMIN_CONFIRMED,
    SUPER_ADMIN_CONFIRMED,
    CANCELLED;

    private static final String RESERVED_SUFFIX = "_RESERVED";
    private static final String CONFIRMED_SUFFIX = "_CONFIRMED";
    private static final String PENDING_APPROVAL_SUFFIX = "_PENDING_APPROVAL";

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
     * Returns true if the given status represents a pending approval state
     * (either {@code PENDING_APPROVAL} or any role-prefixed {@code <ROLE>_PENDING_APPROVAL}).
     */
    public static boolean isPendingApprovalStatus(String status) {
        if (status == null || status.isBlank()) {
            return false;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        return PENDING_APPROVAL.name().equals(normalized) || normalized.endsWith(PENDING_APPROVAL_SUFFIX);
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
        normalized = stripKnownSuffix(normalized);
        return normalized.isBlank() ? RESERVED.name() : normalized + RESERVED_SUFFIX;
    }

    /**
     * Resolves the role-specific pending-approval status (e.g., {@code VESSEL_OWNER} -> {@code VESSEL_OWNER_PENDING_APPROVAL}).
     * Falls back to {@code PENDING_APPROVAL} when no role is available.
     */
    public static String pendingApprovalStatusForRole(String role) {
        String normalized = normalizeRole(role);
        if (normalized == null) {
            return PENDING_APPROVAL.name();
        }
        if (normalized.equals(PENDING_APPROVAL.name()) || normalized.endsWith(PENDING_APPROVAL_SUFFIX)) {
            return normalized;
        }
        normalized = stripKnownSuffix(normalized);
        return normalized.isBlank() ? PENDING_APPROVAL.name() : normalized + PENDING_APPROVAL_SUFFIX;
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
        normalized = stripKnownSuffix(normalized);
        return normalized.isBlank() ? CONFIRMED.name() : normalized + CONFIRMED_SUFFIX;
    }

    /**
     * Resolves the pending-approval status solely from participant presence:
     * {@code VESSEL_OPERATOR_PENDING_APPROVAL} when both {@code sellerId} and {@code captainId}
     * are present, otherwise {@code AGENT_PENDING_APPROVAL}.
     */
    public static String pendingApprovalStatusForParticipants(UUID sellerId, UUID captainId) {
        return (sellerId != null && captainId != null)
                ? VESSEL_OPERATOR_PENDING_APPROVAL.name()
                : AGENT_PENDING_APPROVAL.name();
    }

    /**
     * Resolves the confirmed status solely from participant presence:
     * {@code VESSEL_OPERATOR_CONFIRMED} when both {@code sellerId} and {@code captainId}
     * are present (regardless of whether confirmed by captain, vessel owner, or vessel operator),
     * otherwise {@code AGENT_CONFIRMED}.
     */
    public static String confirmedStatusForParticipants(UUID sellerId, UUID captainId) {
        return (sellerId != null && captainId != null)
                ? VESSEL_OPERATOR_CONFIRMED.name()
                : AGENT_CONFIRMED.name();
    }

    /**
     * Resolves a confirmed status from a JWT role when available, or by converting an existing
     * {@code <ROLE>_RESERVED} or {@code <ROLE>_PENDING_APPROVAL} status into {@code <ROLE>_CONFIRMED}.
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
            if (upper.endsWith(PENDING_APPROVAL_SUFFIX)) {
                String prefix = upper.substring(0, upper.length() - PENDING_APPROVAL_SUFFIX.length());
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
                || isPendingApprovalStatus(normalized)
                || isConfirmedStatus(normalized)
                || CANCELLED.name().equals(normalized);
    }

    private static String stripKnownSuffix(String normalized) {
        if (normalized.endsWith(RESERVED_SUFFIX)) {
            return normalized.substring(0, normalized.length() - RESERVED_SUFFIX.length());
        }
        if (normalized.endsWith(CONFIRMED_SUFFIX)) {
            return normalized.substring(0, normalized.length() - CONFIRMED_SUFFIX.length());
        }
        if (normalized.endsWith(PENDING_APPROVAL_SUFFIX)) {
            return normalized.substring(0, normalized.length() - PENDING_APPROVAL_SUFFIX.length());
        }
        return normalized;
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
