package com.mpeda.app.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

/**
 * Filter that intercepts incoming HTTP requests, validates the Bearer JWT token against
 * the configured secret key, and establishes the Spring Security authentication context.
 */
@Slf4j
@Component
public class JwtFilter extends OncePerRequestFilter {

    private final String secretKey;
    private final ObjectMapper objectMapper;

    @Autowired
    public JwtFilter(
            @Value("${jwt.secret}") String secretKey,
            @Autowired(required = false) ObjectMapper objectMapper
    ) {
        this.secretKey = secretKey;
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
    }

    public JwtFilter(String secretKey) {
        this(secretKey, new ObjectMapper());
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        // Proceed without authentication if no Bearer token is provided
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7).trim();

        // Guard against duplicate "Bearer " if user accidentally pasted "Bearer <token>" in Postman/Swagger
        if (token.startsWith("Bearer ")) {
            token = token.substring(7).trim();
        }
        // Guard against surrounding quotes from JSON copy-paste e.g. "eyJhb..."
        if (token.startsWith("\"") && token.endsWith("\"") && token.length() > 2) {
            token = token.substring(1, token.length() - 1).trim();
        }

        try {
            // Verify and parse JWT payload claims
            JsonNode claims = validateAndParseClaims(token);

            if (claims != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                String username = extractUsername(claims);
                List<SimpleGrantedAuthority> authorities = extractAuthorities(claims);

                if (username != null && !username.isBlank()) {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(username, null, authorities);

                    // Attach claims map to authentication details for downstream controller/service access
                    Map<String, Object> detailsMap = new HashMap<>();
                    detailsMap.put("claims", claims);
                    detailsMap.put("webDetails", new WebAuthenticationDetailsSource().buildDetails(request));
                    authentication.setDetails(detailsMap);

                    SecurityContextHolder.getContext().setAuthentication(authentication);
                    log.debug("JWT verified successfully for user '{}' on path '{}'", username, request.getRequestURI());
                }
            }
        } catch (Exception ex) {
            log.warn("JWT verification failed for request '{}': {}", request.getRequestURI(), ex.getMessage());
            // Clear any partial authentication context on failure
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Validates the JWT signature (HS256/HS384/HS512) and expiration timestamp, then returns the payload JSON node.
     *
     * @param token JWT token string
     * @return JsonNode containing payload claims, or null if invalid/expired
     */
    public JsonNode validateAndParseClaims(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }

        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            log.warn("Malformed JWT token: expected 3 parts, got {}", parts.length);
            return null;
        }

        String headerB64 = parts[0];
        String payloadB64 = parts[1];
        String signatureB64 = parts[2];

        // 1. Verify HMAC signature dynamically according to the header algorithm (HS256, HS384, HS512)
        if (!verifySignature(headerB64, payloadB64, signatureB64)) {
            log.warn("JWT token signature validation failed");
            return null;
        }

        // 2. Decode payload and check expiration
        try {
            byte[] payloadBytes = Base64.getUrlDecoder().decode(payloadB64);
            JsonNode payload = objectMapper.readTree(payloadBytes);

            if (payload.has("exp")) {
                long exp = payload.get("exp").asLong();
                long currentEpochSeconds = Instant.now().getEpochSecond();
                if (currentEpochSeconds > exp) {
                    log.warn("JWT token expired at epoch {}, current epoch is {}", exp, currentEpochSeconds);
                    return null;
                }
            }

            return payload;
        } catch (Exception ex) {
            log.warn("Failed to decode or parse JWT payload: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * Verifies cryptographic HMAC signature using the configured secret key,
     * dynamically selecting the HMAC algorithm (HmacSHA256, HmacSHA384, HmacSHA512)
     * based on the JWT header 'alg'.
     */
    private boolean verifySignature(String headerB64, String payloadB64, String signatureB64) {
        try {
            // Determine algorithm from JWT header
            byte[] headerBytes = Base64.getUrlDecoder().decode(headerB64);
            JsonNode header = objectMapper.readTree(headerBytes);
            String alg = header.hasNonNull("alg") ? header.get("alg").asText().toUpperCase() : "HS256";

            String macAlgorithm;
            switch (alg) {
                case "HS384" -> macAlgorithm = "HmacSHA384";
                case "HS512" -> macAlgorithm = "HmacSHA512";
                case "HS256" -> macAlgorithm = "HmacSHA256";
                default -> {
                    log.warn("Unsupported or disallowed JWT signature algorithm: {}", alg);
                    return false;
                }
            }

            byte[] keyBytes = resolveSecretKeyBytes(this.secretKey);
            Mac mac = Mac.getInstance(macAlgorithm);
            mac.init(new SecretKeySpec(keyBytes, macAlgorithm));

            String signingInput = headerB64 + "." + payloadB64;
            byte[] expectedHash = mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
            byte[] actualHash = Base64.getUrlDecoder().decode(signatureB64);

            return MessageDigest.isEqual(expectedHash, actualHash);
        } catch (Exception ex) {
            log.error("Cryptographic error during JWT signature verification: {}", ex.getMessage());
            return false;
        }
    }

    /**
     * Extracts username/subject from JWT claims (checks 'sub', 'username', 'email', 'userId').
     */
    private String extractUsername(JsonNode claims) {
        if (claims.hasNonNull("sub")) {
            return claims.get("sub").asText();
        }
        if (claims.hasNonNull("username")) {
            return claims.get("username").asText();
        }
        if (claims.hasNonNull("email")) {
            return claims.get("email").asText();
        }
        if (claims.hasNonNull("userId")) {
            return claims.get("userId").asText();
        }
        return null;
    }

    /**
     * Extracts granted authorities/roles from JWT claims ('roles', 'role', 'authorities', 'scope', 'stakeholderType').
     */
    private List<SimpleGrantedAuthority> extractAuthorities(JsonNode claims) {
        Set<String> roles = new HashSet<>();

        // 1. Array of roles: "roles": ["ADMIN", "ROLE_BUYER"]
        if (claims.has("roles") && claims.get("roles").isArray()) {
            for (JsonNode roleNode : claims.get("roles")) {
                roles.add(roleNode.asText());
            }
        }
        // 2. Single role string: "role": "ADMIN"
        if (claims.hasNonNull("role")) {
            roles.add(claims.get("role").asText());
        }
        // 3. Array of authorities: "authorities": ["ROLE_ADMIN"]
        if (claims.has("authorities") && claims.get("authorities").isArray()) {
            for (JsonNode authNode : claims.get("authorities")) {
                roles.add(authNode.asText());
            }
        }
        // 4. Space-delimited scopes: "scope": "read write"
        if (claims.hasNonNull("scope")) {
            for (String s : claims.get("scope").asText().split(" ")) {
                if (!s.isBlank()) {
                    roles.add(s);
                }
            }
        }

        // 5. Stakeholder type claim: "stakeholderType": "MPEDA_OFFICER" or "stakeholder_type": "VESSEL_OPERATOR"
        if (claims.hasNonNull("stakeholderType")) {
            if (claims.get("stakeholderType").isArray()) {
                for (JsonNode node : claims.get("stakeholderType")) {
                    roles.add(node.asText());
                }
            } else {
                roles.add(claims.get("stakeholderType").asText());
            }
        }
        if (claims.hasNonNull("stakeholder_type")) {
            if (claims.get("stakeholder_type").isArray()) {
                for (JsonNode node : claims.get("stakeholder_type")) {
                    roles.add(node.asText());
                }
            } else {
                roles.add(claims.get("stakeholder_type").asText());
            }
        }

        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        for (String role : roles) {
            if (role != null && !role.isBlank()) {
                authorities.add(new SimpleGrantedAuthority(role));
                // Add ROLE_ prefix if missing for compatibility with hasRole() checks
                if (!role.startsWith("ROLE_")) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                }
            }
        }

        return authorities;
    }

    /**
     * Resolves secret key bytes supporting both Base64-encoded keys and plain UTF-8 strings.
     */
    private byte[] resolveSecretKeyBytes(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT secret key is not configured.");
        }

        try {
            byte[] decoded = Base64.getDecoder().decode(secret.trim());
            // If valid Base64 and meets 256-bit (32 bytes) requirement, use decoded bytes
            if (decoded.length >= 32) {
                return decoded;
            }
        } catch (IllegalArgumentException ignored) {
            // Not a valid Base64 string, proceed with UTF-8 bytes
        }

        return secret.trim().getBytes(StandardCharsets.UTF_8);
    }
}
