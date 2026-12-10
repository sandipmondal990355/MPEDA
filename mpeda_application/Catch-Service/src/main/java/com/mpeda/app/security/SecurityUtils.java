package com.mpeda.app.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.mpeda.app.enums.StakeholderType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Utility class providing convenient static access to the current authenticated stakeholder,
 * roles, authorities, and JWT claims from the Spring Security context.
 */
public final class SecurityUtils {

    private SecurityUtils() {
        // Utility class
    }

    /**
     * Retrieves the current Authentication object if authenticated.
     */
    public static Optional<Authentication> getAuthentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        return Optional.of(authentication);
    }

    /**
     * Returns the username / subject of the currently authenticated user.
     */
    public static Optional<String> getCurrentUsername() {
        return getAuthentication().map(Authentication::getName);
    }

    /**
     * Returns all granted authorities/roles for the currently authenticated user.
     */
    public static Set<String> getCurrentRoles() {
        return getAuthentication()
                .map(auth -> auth.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toSet()))
                .orElse(Collections.emptySet());
    }

    /**
     * Returns the primary StakeholderType of the currently authenticated user if matched.
     */
    public static Optional<StakeholderType> getCurrentStakeholderType() {
        Set<String> roles = getCurrentRoles();
        for (String role : roles) {
            StakeholderType type = StakeholderType.fromString(role);
            if (type != null) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    /**
     * Checks if current user possesses the given StakeholderType role.
     */
    public static boolean hasRole(StakeholderType stakeholderType) {
        if (stakeholderType == null) {
            return false;
        }
        Set<String> roles = getCurrentRoles();
        return roles.contains(stakeholderType.getAuthority()) || roles.contains(stakeholderType.name());
    }

    /**
     * Checks if current user possesses the given role string (handles with or without 'ROLE_').
     */
    public static boolean hasRole(String role) {
        if (role == null || role.isBlank()) {
            return false;
        }
        String authority = role.startsWith("ROLE_") ? role : "ROLE_" + role;
        Set<String> roles = getCurrentRoles();
        return roles.contains(authority) || roles.contains(role);
    }

    /**
     * Quick check if current authenticated user has MPEDA_OFFICER administrative role.
     */
    public static boolean isMpedaOfficer() {
        return hasRole(StakeholderType.MPEDA_OFFICER);
    }

    /**
     * Returns the decoded JWT claims JsonNode stored in Authentication details if available.
     */
    @SuppressWarnings("unchecked")
    public static Optional<JsonNode> getCurrentClaims() {
        return getAuthentication()
                .map(Authentication::getDetails)
                .filter(Map.class::isInstance)
                .map(details -> (Map<String, Object>) details)
                .map(map -> map.get("claims"))
                .filter(JsonNode.class::isInstance)
                .map(JsonNode.class::cast);
    }

    /**
     * Extracts the primary role from the JWT claims ("role" first, then "roles", "stakeholderType",
     * "stakeholder_type", and finally Spring Security authorities), normalized without the "ROLE_" prefix.
     */
    public static Optional<String> getCurrentJwtRole() {
        Optional<JsonNode> claimsOpt = getCurrentClaims();
        if (claimsOpt.isPresent()) {
            JsonNode claims = claimsOpt.get();
            Optional<String> directRole = normalizeClaimRole(claims.get("role"));
            if (directRole.isPresent()) {
                return directRole;
            }
            if (claims.has("roles") && claims.get("roles").isArray()) {
                for (JsonNode node : claims.get("roles")) {
                    Optional<String> fromArray = normalizeClaimRole(node);
                    if (fromArray.isPresent()) {
                        return fromArray;
                    }
                }
            }
            Optional<String> stakeholderType = normalizeClaimRole(claims.get("stakeholderType"));
            if (stakeholderType.isPresent()) {
                return stakeholderType;
            }
            Optional<String> snakeStakeholderType = normalizeClaimRole(claims.get("stakeholder_type"));
            if (snakeStakeholderType.isPresent()) {
                return snakeStakeholderType;
            }
        }

        for (String authority : getCurrentRoles()) {
            Optional<String> normalized = normalizeRoleString(authority);
            if (normalized.isPresent()) {
                return normalized;
            }
        }
        return Optional.empty();
    }

    /**
     * Extracts the authenticated user's UUID from JWT claims ("id", "userUuid", "user_uuid",
     * "userId", "user_id", or "sub"), or from the Authentication principal name if it is a valid UUID.
     */
    public static Optional<UUID> getCurrentUserId() {
        Optional<JsonNode> claimsOpt = getCurrentClaims();
        if (claimsOpt.isPresent()) {
            JsonNode claims = claimsOpt.get();
            for (String key : new String[]{"id", "userUuid", "user_uuid", "userId", "user_id", "sub"}) {
                Optional<UUID> parsed = parseUuidNode(claims.get(key));
                if (parsed.isPresent()) {
                    return parsed;
                }
            }
        }
        return getCurrentUsername().flatMap(SecurityUtils::parseUuidString);
    }

    private static Optional<UUID> parseUuidNode(JsonNode node) {
        if (node == null || node.isNull()) {
            return Optional.empty();
        }
        return parseUuidString(node.asText(null));
    }

    private static Optional<UUID> parseUuidString(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(raw.trim()));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    private static Optional<String> normalizeClaimRole(JsonNode node) {
        if (node == null || node.isNull()) {
            return Optional.empty();
        }
        if (node.isArray()) {
            for (JsonNode element : node) {
                Optional<String> normalized = normalizeRoleString(element.asText(null));
                if (normalized.isPresent()) {
                    return normalized;
                }
            }
            return Optional.empty();
        }
        return normalizeRoleString(node.asText(null));
    }

    private static Optional<String> normalizeRoleString(String role) {
        if (role == null || role.isBlank()) {
            return Optional.empty();
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith(StakeholderType.ROLE_PREFIX)) {
            normalized = normalized.substring(StakeholderType.ROLE_PREFIX.length());
        }
        return normalized.isBlank() ? Optional.empty() : Optional.of(normalized);
    }
}