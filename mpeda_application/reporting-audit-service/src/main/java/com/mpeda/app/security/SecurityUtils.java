package com.mpeda.app.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.mpeda.app.enums.StakeholderType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
}
