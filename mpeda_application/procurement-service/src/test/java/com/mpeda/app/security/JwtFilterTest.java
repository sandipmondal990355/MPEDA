package com.mpeda.app.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtFilterTest {

    private static final String SECRET_KEY = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private JwtFilter jwtFilter;
    private ObjectMapper objectMapper;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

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

    @Test
    void shouldAuthenticateValidJwtToken() throws ServletException, IOException {
        long futureExp = Instant.now().getEpochSecond() + 3600;
        String validToken = createToken("admin_user", futureExp, "[\"ROLE_ADMIN\", \"ROLE_BUYER\"]", null, SECRET_KEY);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + validToken);

        jwtFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(request, response);
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("admin_user", SecurityContextHolder.getContext().getAuthentication().getName());
        assertTrue(SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                .stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void shouldAuthenticateStakeholderTypeClaim() throws ServletException, IOException {
        long futureExp = Instant.now().getEpochSecond() + 3600;
        String validToken = createToken("mpeda_user", futureExp, null, "MPEDA_OFFICER", SECRET_KEY);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + validToken);

        jwtFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(request, response);
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("mpeda_user", SecurityContextHolder.getContext().getAuthentication().getName());
        assertTrue(SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                .stream().anyMatch(a -> a.getAuthority().equals("ROLE_MPEDA_OFFICER")));
    }

    @Test
    void shouldRejectExpiredJwtToken() throws ServletException, IOException {
        long pastExp = Instant.now().getEpochSecond() - 3600;
        String expiredToken = createToken("admin_user", pastExp, "[\"ROLE_ADMIN\"]", null, SECRET_KEY);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + expiredToken);

        jwtFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void shouldRejectInvalidSignatureToken() throws ServletException, IOException {
        long futureExp = Instant.now().getEpochSecond() + 3600;
        String forgedSecret = Base64.getEncoder().encodeToString("wrongSecretKeyWithDifferentSignature1234567890".getBytes(StandardCharsets.UTF_8));
        String forgedToken = createToken("admin_user", futureExp, "[\"ROLE_ADMIN\"]", null, forgedSecret);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + forgedToken);

        jwtFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void shouldProceedWhenNoAuthorizationHeaderPresent() throws ServletException, IOException {
        when(request.getHeader("Authorization")).thenReturn(null);

        jwtFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private String createToken(String subject, long exp, String rolesJson, String stakeholderType, String secret) {
        try {
            String headerJson = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
            StringBuilder payloadJson = new StringBuilder("{");
            payloadJson.append(String.format("\"sub\":\"%s\",\"exp\":%d", subject, exp));
            if (rolesJson != null) {
                payloadJson.append(String.format(",\"roles\":%s", rolesJson));
            }
            if (stakeholderType != null) {
                payloadJson.append(String.format(",\"stakeholderType\":\"%s\"", stakeholderType));
            }
            payloadJson.append("}");

            String headerB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
            String payloadB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(payloadJson.toString().getBytes(StandardCharsets.UTF_8));

            String signingInput = headerB64 + "." + payloadB64;
            byte[] keyBytes = Base64.getDecoder().decode(secret.trim());
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keyBytes, "HmacSHA256"));
            byte[] signature = mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
            String signatureB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(signature);

            return headerB64 + "." + payloadB64 + "." + signatureB64;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
