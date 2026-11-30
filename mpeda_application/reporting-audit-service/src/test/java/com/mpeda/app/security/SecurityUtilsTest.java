package com.mpeda.app.security;

import com.mpeda.app.enums.StakeholderType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SecurityUtilsTest {

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testStakeholderTypeFromString() {
        assertEquals(StakeholderType.MPEDA_OFFICER, StakeholderType.fromString("MPEDA_OFFICER"));
        assertEquals(StakeholderType.MPEDA_OFFICER, StakeholderType.fromString("ROLE_MPEDA_OFFICER"));
        assertEquals(StakeholderType.VESSEL_OPERATOR, StakeholderType.fromString("vessel_operator"));
        assertEquals(StakeholderType.AGENT, StakeholderType.fromString("ROLE_AGENT"));
        assertEquals(StakeholderType.EXPORTER, StakeholderType.fromString("EXPORTER"));
        assertEquals(StakeholderType.PROCESSING_UNIT, StakeholderType.fromString("processing_unit"));
        assertNull(StakeholderType.fromString("UNKNOWN_ROLE"));
        assertNull(StakeholderType.fromString(null));
    }

    @Test
    void testSecurityUtilsWithAuthentication() {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "officer_user",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_MPEDA_OFFICER"), new SimpleGrantedAuthority("MPEDA_OFFICER"))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertEquals(Optional.of("officer_user"), SecurityUtils.getCurrentUsername());
        assertTrue(SecurityUtils.isMpedaOfficer());
        assertTrue(SecurityUtils.hasRole(StakeholderType.MPEDA_OFFICER));
        assertFalse(SecurityUtils.hasRole(StakeholderType.VESSEL_OPERATOR));
        assertEquals(Optional.of(StakeholderType.MPEDA_OFFICER), SecurityUtils.getCurrentStakeholderType());
    }

    @Test
    void testSecurityUtilsWithoutAuthentication() {
        SecurityContextHolder.clearContext();

        assertFalse(SecurityUtils.getAuthentication().isPresent());
        assertEquals(Optional.empty(), SecurityUtils.getCurrentUsername());
        assertFalse(SecurityUtils.isMpedaOfficer());
        assertEquals(Set.of(), SecurityUtils.getCurrentRoles());
        assertEquals(Optional.empty(), SecurityUtils.getCurrentStakeholderType());
    }
}
