package com.mpeda.app.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtFilterTest {

    private static final String SECRET_KEY = "c2VjcmV0LWtleS1mb3ItbXBlZGEtcHJvY3VyZW1lbnQtc2VydmljZS1qd3QtdmVyaWZpY2F0aW9uLTIwMjY=";
    private JwtFilter jwtFilter;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        jwtFilter = new JwtFilter(SECRET_KEY, objectMapper);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private String createToken(Map<String, Object> payloadMap) throws Exception {
        String headerJson = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
        String payloadJson = objectMapper.writeValueAsString(payloadMap);

        String headerB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
        String payloadB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));

        String signingInput = headerB64 + "." + payloadB64;
        byte[] keyBytes = Base64.getDecoder().decode(SECRET_KEY);

        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(keyBytes, "HmacSHA256"));
        byte[] signatureBytes = mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        String signatureB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(signatureBytes);

        return headerB64 + "." + payloadB64 + "." + signatureB64;
    }

    @Test
    void testFilterWithStakeholderTypeClaim() throws Exception {
        Map<String, Object> claims = Map.of(
                "sub", "test.officer@mpeda.gov.in",
                "stakeholderType", "MPEDA_OFFICER",
                "exp", Instant.now().getEpochSecond() + 3600
        );
        String token = createToken(claims);

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain filterChain = mock(FilterChain.class);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        when(request.getRequestURI()).thenReturn("/api/v1/species");

        jwtFilter.doFilter(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("test.officer@mpeda.gov.in", auth.getName());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MPEDA_OFFICER")));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void testFilterWithVesselOperatorStakeholderType() throws Exception {
        Map<String, Object> claims = Map.of(
                "sub", "vessel_owner_42",
                "stakeholderType", "VESSEL_OPERATOR",
                "exp", Instant.now().getEpochSecond() + 3600
        );
        String token = createToken(claims);

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain filterChain = mock(FilterChain.class);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        when(request.getRequestURI()).thenReturn("/api/v1/vessels");

        jwtFilter.doFilter(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("vessel_owner_42", auth.getName());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_VESSEL_OPERATOR")));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void testFilterWithHS384AlgorithmAndProjectSecretKey() throws Exception {
        String projectSecret = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
        JwtFilter projectFilter = new JwtFilter(projectSecret, objectMapper);

        String headerJson = "{\"alg\":\"HS384\",\"typ\":\"JWT\"}";
        Map<String, Object> payloadMap = Map.of(
                "sub", "MPEDA_VER_2026-97881",
                "roles", java.util.List.of("VESSEL_OPERATOR"),
                "stakeholderType", "VESSEL_OPERATOR",
                "email", "sandip_mondal@cms.co.in",
                "exp", Instant.now().getEpochSecond() + 3600
        );
        String payloadJson = objectMapper.writeValueAsString(payloadMap);

        String headerB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
        String payloadB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = headerB64 + "." + payloadB64;

        byte[] keyBytes = Base64.getDecoder().decode(projectSecret);
        Mac mac = Mac.getInstance("HmacSHA384");
        mac.init(new SecretKeySpec(keyBytes, "HmacSHA384"));
        byte[] sigBytes = mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        String signatureB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(sigBytes);

        String hs384Token = headerB64 + "." + payloadB64 + "." + signatureB64;

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain filterChain = mock(FilterChain.class);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + hs384Token);
        when(request.getRequestURI()).thenReturn("/api/v1/species");

        projectFilter.doFilter(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("MPEDA_VER_2026-97881", auth.getName());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_VESSEL_OPERATOR")));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void testFilterWithWebRoleOperatorToken() throws Exception {
        Map<String, Object> claims = Map.of(
                "sub", "MPEDA_WEB_OP_01",
                "roles", java.util.List.of("OPERATOR"),
                "role", "OPERATOR",
                "isWebLogin", true,
                "exp", Instant.now().getEpochSecond() + 3600
        );
        String token = createToken(claims);

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain filterChain = mock(FilterChain.class);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        when(request.getRequestURI()).thenReturn("/api/v1/vessels");

        jwtFilter.doFilter(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("MPEDA_WEB_OP_01", auth.getName());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_OPERATOR")));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void testFilterWithMobileRoleAndWebRoleClaims() throws Exception {
        Map<String, Object> claims = Map.of(
                "sub", "super_admin_1",
                "mobileRole", "SUPER_ADMIN",
                "status", "ACTIVE",
                "exp", Instant.now().getEpochSecond() + 3600
        );
        String token = createToken(claims);

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain filterChain = mock(FilterChain.class);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        when(request.getRequestURI()).thenReturn("/api/v1/species");

        jwtFilter.doFilter(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN")));
        verify(filterChain).doFilter(request, response);
    }
}
