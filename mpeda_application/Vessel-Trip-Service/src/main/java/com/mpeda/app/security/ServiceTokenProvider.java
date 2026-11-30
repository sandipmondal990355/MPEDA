package com.mpeda.app.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

/**
 * Builds a short-lived internal JWT (signed with the shared jwt.secret) for service-to-service calls.
 * Always uses the internal token (not the caller's token) because Identity's user lookup
 * is restricted to SUPER_ADMIN / MPEDA_OFFICER, which a harbour master's token does not have.
 * Who may call OUR endpoint is enforced in this service.
 */
@Slf4j
@Component
public class ServiceTokenProvider {

    private final String secretKey;

    public ServiceTokenProvider(@Value("${jwt.secret}") String secretKey) {
        this.secretKey = secretKey;
    }

    public String resolveAuthorizationHeader() {
        try {
            String headerJson = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
            long now = Instant.now().getEpochSecond();
            String payloadJson = String.format(
                    "{\"sub\":\"vessel-trip-service\",\"roles\":[\"ROLE_MPEDA_OFFICER\"],\"stakeholderType\":\"MPEDA_OFFICER\",\"iat\":%d,\"exp\":%d}",
                    now, now + 300);

            Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
            String signingInput = enc.encodeToString(headerJson.getBytes(StandardCharsets.UTF_8))
                    + "." + enc.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(resolveSecretKeyBytes(secretKey), "HmacSHA256"));
            String signature = enc.encodeToString(mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8)));
            return "Bearer " + signingInput + "." + signature;
        } catch (Exception ex) {
            log.error("Failed to generate internal service JWT: {}", ex.getMessage());
            throw new IllegalStateException("Could not generate service authorization token", ex);
        }
    }

    private byte[] resolveSecretKeyBytes(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT secret key is not configured.");
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(secret.trim());
            if (decoded.length >= 32) {
                return decoded;
            }
        } catch (IllegalArgumentException ignored) {
            // not Base64 -> use UTF-8 bytes (same rule as JwtFilter)
        }
        return secret.trim().getBytes(StandardCharsets.UTF_8);
    }
}
