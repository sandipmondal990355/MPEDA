package com.mpeda.app.service.impl;

import com.mpeda.app.dto.response.HarbourDetailsDto;
import com.mpeda.app.dto.response.UserResponseDto;
import com.mpeda.app.enums.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HarbourLookupServiceTest {

    @Mock
    private NamedParameterJdbcTemplate jdbcTemplate;

    private HarbourLookupService harbourLookupService;

    @BeforeEach
    void setUp() {
        harbourLookupService = new HarbourLookupService(jdbcTemplate);
    }

    @Test
    void findByHomePort_blankOrNull_returnsNullWithoutQuery() {
        assertNull(harbourLookupService.findByHomePort(null));
        assertNull(harbourLookupService.findByHomePort("   "));
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void findByHomePort_validUuid_returnsHarbourDetails() throws Exception {
        UUID harbourId = UUID.randomUUID();
        doAnswer(invocation -> {
            RowCallbackHandler handler = invocation.getArgument(2);
            ResultSet rs = mock(ResultSet.class);
            when(rs.getObject("id", UUID.class)).thenReturn(harbourId);
            when(rs.getString("code")).thenReturn("HBR-COCHIN-01");
            when(rs.getString("name")).thenReturn("Cochin Fisheries Harbour");
            when(rs.getString("state")).thenReturn("Kerala");
            when(rs.getString("country")).thenReturn("INDIA");
            when(rs.getBigDecimal("latitude")).thenReturn(new BigDecimal("9.9312330"));
            when(rs.getBigDecimal("longitude")).thenReturn(new BigDecimal("76.2673040"));
            when(rs.getObject("active", Boolean.class)).thenReturn(true);
            handler.processRow(rs);
            return null;
        }).when(jdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowCallbackHandler.class));

        HarbourDetailsDto details = harbourLookupService.findByHomePort(harbourId.toString());

        assertNotNull(details);
        assertEquals(harbourId, details.id());
        assertEquals("HBR-COCHIN-01", details.code());
        assertEquals("Cochin Fisheries Harbour", details.name());
        assertEquals("Kerala", details.state());
        assertEquals("INDIA", details.country());
        assertEquals(new BigDecimal("9.9312330"), details.latitude());
        assertEquals(new BigDecimal("76.2673040"), details.longitude());
        assertTrue(details.active());
    }

    @Test
    @SuppressWarnings("unchecked")
    void findByHomePort_nonUuidIdentifier_usesCodeOrNameFallback() {
        UUID harbourId = UUID.randomUUID();
        HarbourDetailsDto expected = new HarbourDetailsDto(
                harbourId, "HBR-COCHIN-01", "Cochin Fisheries Harbour", "Kerala", "INDIA",
                new BigDecimal("9.9312330"), new BigDecimal("76.2673040"), true);

        when(jdbcTemplate.query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
                .thenReturn(List.of(expected));

        HarbourDetailsDto actual = harbourLookupService.findByHomePort("HBR-COCHIN-01");

        assertEquals(expected, actual);
    }

    @Test
    void findByHomePort_dbFailure_returnsNullGracefully() {
        UUID harbourId = UUID.randomUUID();
        doThrow(new DataAccessResourceFailureException("DB down"))
                .when(jdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowCallbackHandler.class));

        HarbourDetailsDto details = harbourLookupService.findByHomePort(harbourId.toString());

        assertNull(details);
    }

    @Test
    void enrich_attachesHomePortDetailsWhenFound() throws Exception {
        UUID harbourId = UUID.randomUUID();
        doAnswer(invocation -> {
            RowCallbackHandler handler = invocation.getArgument(2);
            ResultSet rs = mock(ResultSet.class);
            when(rs.getObject("id", UUID.class)).thenReturn(harbourId);
            when(rs.getString("code")).thenReturn("HBR-COCHIN-01");
            when(rs.getString("name")).thenReturn("Cochin Fisheries Harbour");
            when(rs.getString("state")).thenReturn("Kerala");
            when(rs.getString("country")).thenReturn("INDIA");
            when(rs.getBigDecimal("latitude")).thenReturn(new BigDecimal("9.9312330"));
            when(rs.getBigDecimal("longitude")).thenReturn(new BigDecimal("76.2673040"));
            when(rs.getObject("active", Boolean.class)).thenReturn(true);
            handler.processRow(rs);
            return null;
        }).when(jdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowCallbackHandler.class));

        UserResponseDto base = new UserResponseDto(
                UUID.randomUUID(), "MPEDA-MOB-AG-2026-00001", "Agent", null, "User", "Agent User",
                "agent@test.com", false, "9876543210", true, Set.of("AGENT"),
                null, harbourId.toString(), null, "Kochi", null, UserStatus.ACTIVE, "en", "APPROVED",
                LocalDateTime.now(), LocalDateTime.now()
        );

        UserResponseDto enriched = HarbourLookupService.enrich(base, harbourLookupService);

        assertEquals(harbourId.toString(), enriched.homePort());
        assertNotNull(enriched.homePortDetails());
        assertEquals(harbourId, enriched.homePortDetails().id());
        assertEquals("Cochin Fisheries Harbour", enriched.homePortDetails().name());
    }

    @Test
    void findByHomePorts_emptyInput_returnsEmptyMap() {
        Map<String, HarbourDetailsDto> result = harbourLookupService.findByHomePorts(List.of());
        assertTrue(result.isEmpty());
        verifyNoInteractions(jdbcTemplate);
    }
}
