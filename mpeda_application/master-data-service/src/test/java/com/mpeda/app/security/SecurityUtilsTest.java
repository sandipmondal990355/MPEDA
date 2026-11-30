package com.mpeda.app.security;

import com.mpeda.app.enums.MobileRole;
import com.mpeda.app.enums.StakeholderType;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.enums.WebRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SecurityUtilsTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testStakeholderTypeFromString() {
        assertEquals(StakeholderType.SUPER_ADMIN, StakeholderType.fromString("SUPER_ADMIN"));
        assertEquals(StakeholderType.SUPER_ADMIN, StakeholderType.fromString("role_super_admin"));
        assertEquals(StakeholderType.ADMIN, StakeholderType.fromString("ROLE_ADMIN"));
        assertEquals(StakeholderType.MPEDA_OFFICER, StakeholderType.fromString("MPEDA_OFFICER"));
        assertEquals(StakeholderType.MPEDA_OFFICER, StakeholderType.fromString("ROLE_MPEDA_OFFICER"));
        assertEquals(StakeholderType.OPERATOR, StakeholderType.fromString("operator"));
        assertEquals(StakeholderType.VESSEL_OPERATOR, StakeholderType.fromString("vessel_operator"));
        assertEquals(StakeholderType.CAPTAIN, StakeholderType.fromString("ROLE_CAPTAIN"));
        assertEquals(StakeholderType.AGENT, StakeholderType.fromString("ROLE_AGENT"));
        assertEquals(StakeholderType.EXPORTER, StakeholderType.fromString("EXPORTER"));
        assertEquals(StakeholderType.PROCESSING_UNIT, StakeholderType.fromString("processing_unit"));
        assertNull(StakeholderType.fromString("UNKNOWN_ROLE"));
        assertNull(StakeholderType.fromString(null));
    }

    @Test
    void testMobileAndWebRoleConversions() {
        for (MobileRole role : MobileRole.values()) {
            StakeholderType mapped = StakeholderType.fromMobileRole(role);
            assertNotNull(mapped);
            assertTrue(mapped.isMobileRole());
            assertEquals(Optional.of(role), mapped.toMobileRole());
        }
        for (WebRole role : WebRole.values()) {
            StakeholderType mapped = StakeholderType.fromWebRole(role);
            assertNotNull(mapped);
            assertTrue(mapped.isWebRole());
            assertEquals(Optional.of(role), mapped.toWebRole());
        }

        assertTrue(StakeholderType.SUPER_ADMIN.isMobileRole());
        assertTrue(StakeholderType.SUPER_ADMIN.isWebRole());
        assertTrue(StakeholderType.ADMIN.isMobileRole());
        assertFalse(StakeholderType.ADMIN.isWebRole());
        assertFalse(StakeholderType.MPEDA_OFFICER.isMobileRole());
        assertTrue(StakeholderType.MPEDA_OFFICER.isWebRole());
        assertFalse(StakeholderType.OPERATOR.isMobileRole());
        assertTrue(StakeholderType.OPERATOR.isWebRole());
        assertNull(StakeholderType.fromMobileRole(null));
        assertNull(StakeholderType.fromWebRole(null));
    }

    @Test
    void testSecurityUtilsWithWebRoleAuthentication() {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "officer_user",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_MPEDA_OFFICER"), new SimpleGrantedAuthority("MPEDA_OFFICER"))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertEquals(Optional.of("officer_user"), SecurityUtils.getCurrentUsername());
        assertTrue(SecurityUtils.isMpedaOfficer());
        assertTrue(SecurityUtils.isAdminOrOfficer());
        assertFalse(SecurityUtils.isSuperAdmin());
        assertFalse(SecurityUtils.isAdmin());
        assertFalse(SecurityUtils.isOperator());
        assertTrue(SecurityUtils.hasRole(StakeholderType.MPEDA_OFFICER));
        assertTrue(SecurityUtils.hasRole(WebRole.MPEDA_OFFICER));
        assertFalse(SecurityUtils.hasRole(StakeholderType.VESSEL_OPERATOR));
        assertEquals(Optional.of(StakeholderType.MPEDA_OFFICER), SecurityUtils.getCurrentStakeholderType());
        assertEquals(Optional.of(WebRole.MPEDA_OFFICER), SecurityUtils.getCurrentWebRole());
        assertEquals(Optional.empty(), SecurityUtils.getCurrentMobileRole());
    }

    @Test
    void testSecurityUtilsWithMobileRoleAndUserStatusClaims() {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "admin_mobile",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("ADMIN"))
        );
        auth.setDetails(Map.of("claims", objectMapper.valueToTree(Map.of("status", "ACTIVE"))));
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertTrue(SecurityUtils.isAdmin());
        assertTrue(SecurityUtils.isAdminOrOfficer());
        assertTrue(SecurityUtils.hasRole(MobileRole.ADMIN));
        assertEquals(Optional.of(MobileRole.ADMIN), SecurityUtils.getCurrentMobileRole());
        assertEquals(Optional.empty(), SecurityUtils.getCurrentWebRole());
        assertEquals(Optional.of(UserStatus.ACTIVE), SecurityUtils.getCurrentUserStatus());
    }

    @Test
    void testSecurityUtilsWithoutAuthentication() {
        SecurityContextHolder.clearContext();

        assertFalse(SecurityUtils.getAuthentication().isPresent());
        assertEquals(Optional.empty(), SecurityUtils.getCurrentUsername());
        assertFalse(SecurityUtils.isMpedaOfficer());
        assertFalse(SecurityUtils.isSuperAdmin());
        assertFalse(SecurityUtils.isAdmin());
        assertFalse(SecurityUtils.isOperator());
        assertFalse(SecurityUtils.isAdminOrOfficer());
        assertEquals(Set.of(), SecurityUtils.getCurrentRoles());
        assertEquals(Optional.empty(), SecurityUtils.getCurrentStakeholderType());
        assertEquals(Optional.empty(), SecurityUtils.getCurrentMobileRole());
        assertEquals(Optional.empty(), SecurityUtils.getCurrentWebRole());
        assertEquals(Optional.empty(), SecurityUtils.getCurrentUserStatus());
    }
}
