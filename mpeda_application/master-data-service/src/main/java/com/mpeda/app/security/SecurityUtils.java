package com.mpeda.app.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.mpeda.app.enums.MobileRole;
import com.mpeda.app.enums.StakeholderType;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.enums.WebRole;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Utility class providing convenient static access to the current authenticated stakeholder,
 * mobile/web roles, user status, authorities, and JWT claims from the Spring Security context.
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
        for (String role : getCurrentRoles()) {
            StakeholderType type = StakeholderType.fromString(role);
            if (type != null) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the current user's {@link MobileRole} if their active authority maps to a mobile role.
     */
    public static Optional<MobileRole> getCurrentMobileRole() {
        for (String role : getCurrentRoles()) {
            StakeholderType type = StakeholderType.fromString(role);
            if (type != null && type.isMobileRole()) {
                return type.toMobileRole();
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the current user's {@link WebRole} if their active authority maps to a web portal role.
     */
    public static Optional<WebRole> getCurrentWebRole() {
        for (String role : getCurrentRoles()) {
            StakeholderType type = StakeholderType.fromString(role);
            if (type != null && type.isWebRole()) {
                return type.toWebRole();
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the current user's {@link UserStatus} extracted from the JWT {@code status} claim if present.
     */
    public static Optional<UserStatus> getCurrentUserStatus() {
        return getCurrentClaims()
                .map(claims -> claims.path("status").asText(null))
                .filter(status -> !status.isBlank())
                .flatMap(status -> {
                    try {
                        return Optional.of(UserStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)));
                    } catch (IllegalArgumentException ex) {
                        return Optional.empty();
                    }
                });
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
     * Checks if current user possesses the given {@link MobileRole}.
     */
    public static boolean hasRole(MobileRole mobileRole) {
        return mobileRole != null && hasRole(StakeholderType.fromMobileRole(mobileRole));
    }

    /**
     * Checks if current user possesses the given {@link WebRole}.
     */
    public static boolean hasRole(WebRole webRole) {
        return webRole != null && hasRole(StakeholderType.fromWebRole(webRole));
    }

    /**
     * Checks if current user possesses the given role string (handles with or without 'ROLE_').
     */
    public static boolean hasRole(String role) {
        if (role == null || role.isBlank()) {
            return false;
        }
        String trimmed = role.trim();
        String authority = trimmed.startsWith("ROLE_") ? trimmed : "ROLE_" + trimmed;
        Set<String> roles = getCurrentRoles();
        return roles.contains(authority) || roles.contains(trimmed);
    }

    /**
     * Quick check if current authenticated user has SUPER_ADMIN role.
     */
    public static boolean isSuperAdmin() {
        return hasRole(StakeholderType.SUPER_ADMIN);
    }

    /**
     * Quick check if current authenticated user has ADMIN mobile role.
     */
    public static boolean isAdmin() {
        return hasRole(StakeholderType.ADMIN);
    }

    /**
     * Quick check if current authenticated user has MPEDA_OFFICER administrative role.
     */
    public static boolean isMpedaOfficer() {
        return hasRole(StakeholderType.MPEDA_OFFICER);
    }

    /**
     * Quick check if current authenticated user has OPERATOR web portal role.
     */
    public static boolean isOperator() {
        return hasRole(StakeholderType.OPERATOR);
    }

    /**
     * Quick check if current user holds an administrative or officer role
     * (SUPER_ADMIN, ADMIN, or MPEDA_OFFICER).
     */
    public static boolean isAdminOrOfficer() {
        return isSuperAdmin() || isAdmin() || isMpedaOfficer();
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
}
