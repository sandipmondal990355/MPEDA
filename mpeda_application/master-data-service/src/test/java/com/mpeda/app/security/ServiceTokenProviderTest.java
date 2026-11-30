package com.mpeda.app.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServiceTokenProviderTest {

    private final String secret = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private final ServiceTokenProvider provider = new ServiceTokenProvider(secret);

    @Test
    @DisplayName("Generates a valid signed Bearer token with 3 JWT segments")
    void testGenerateInternalServiceToken() {
        String tokenHeader = provider.generateInternalServiceToken();
        assertNotNull(tokenHeader);
        assertTrue(tokenHeader.startsWith("Bearer "));

        String rawToken = tokenHeader.substring(7);
        String[] parts = rawToken.split("\\.");
        assertEquals(3, parts.length);

        // Verify that JwtFilter can validate and parse the generated token
        JwtFilter jwtFilter = new JwtFilter(secret);
        var claims = jwtFilter.validateAndParseClaims(rawToken);
        assertNotNull(claims);
        assertEquals("master-data-service", claims.get("sub").asText());
    }
}

