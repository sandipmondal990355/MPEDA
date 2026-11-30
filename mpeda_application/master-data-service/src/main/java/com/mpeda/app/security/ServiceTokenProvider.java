//package com.mpeda.app.security;
//
//import jakarta.servlet.http.HttpServletRequest;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.http.HttpHeaders;
//import org.springframework.stereotype.Component;
//import org.springframework.web.context.request.RequestContextHolder;
//import org.springframework.web.context.request.ServletRequestAttributes;
//
//import javax.crypto.Mac;
//import javax.crypto.spec.SecretKeySpec;
//import java.nio.charset.StandardCharsets;
//import java.time.Instant;
//import java.util.Base64;
//
///**
// * Provides JWT Authorization headers for outbound inter-service calls.
// * Forwards existing caller Bearer token if available in the current HTTP request context,
// * or generates a valid signed internal system token using the shared jwt.secret.
// */
//@Slf4j
//@Component
//public class ServiceTokenProvider {
//
//    private final String secretKey;
//
//    public ServiceTokenProvider(@Value("${jwt.secret}") String secretKey) {
//        this.secretKey = secretKey;
//    }
//
//    /**
//     * Resolves the Authorization header to pass to downstream services.
//     *
//     * @return Full header string, e.g. "Bearer eyJhbGciOi..."
//     */
//    public String resolveAuthorizationHeader() {
//        // 1. Try to propagate incoming Authorization header
//        try {
//            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
//            if (attributes != null) {
//                HttpServletRequest request = attributes.getRequest();
//                String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
//                if (authHeader != null && authHeader.trim().startsWith("Bearer ")) {
//                    return authHeader.trim();
//                }
//            }
//        } catch (Exception ex) {
//            log.debug("Unable to extract caller authorization header: {}", ex.getMessage());
//        }
//
//        // 2. Fallback to generating an internal service token
//        return generateInternalServiceToken();
//    }
//
//    /**
//     * Generates a signed HS256 JWT for master-data-service with MPEDA_OFFICER privileges.
//     */
//    public String generateInternalServiceToken() {
//        try {
//            String headerJson = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
//            long now = Instant.now().getEpochSecond();
//            long exp = now + 300; // 5 minutes validity
//            String payloadJson = String.format(
//                    "{\"sub\":\"master-data-service\",\"roles\":[\"ROLE_MPEDA_OFFICER\"],\"stakeholderType\":\"MPEDA_OFFICER\",\"iat\":%d,\"exp\":%d}",
//                    now, exp
//            );
//
//            String headerB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
//            String payloadB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
//
//            String signingInput = headerB64 + "." + payloadB64;
//            Mac mac = Mac.getInstance("HmacSHA256");
//            byte[] keyBytes = resolveSecretKeyBytes(this.secretKey);
//            mac.init(new SecretKeySpec(keyBytes, "HmacSHA256"));
//            byte[] signature = mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
//            String signatureB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
//
//            return "Bearer " + signingInput + "." + signatureB64;
//        } catch (Exception ex) {
//            log.error("Failed to generate internal service JWT: {}", ex.getMessage());
//            throw new IllegalStateException("Could not generate service authorization token", ex);
//        }
//    }
//
//    private byte[] resolveSecretKeyBytes(String secret) {
//        if (secret == null || secret.isBlank()) {
//            throw new IllegalStateException("JWT secret key is not configured.");
//        }
//        try {
//            byte[] decoded = Base64.getDecoder().decode(secret.trim());
//            if (decoded.length >= 32) {
//                return decoded;
//            }
//        } catch (IllegalArgumentException ignored) {
//            // fallback to utf8 bytes
//        }
//        return secret.trim().getBytes(StandardCharsets.UTF_8);
//    }
//}
package com.mpeda.app.security;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

/**
 * Provides JWT Authorization headers for outbound inter-service calls.
 * Forwards existing caller Bearer token if available in the current HTTP request context,
 * or generates a valid signed internal system token using the shared jwt.secret.
 */
@Slf4j
@Component
public class ServiceTokenProvider {

    private final String secretKey;

    public ServiceTokenProvider(@Value("${jwt.secret}") String secretKey) {
        this.secretKey = secretKey;
    }

    /**
     * Resolves the Authorization header to pass to downstream services.
     *
     * @return Full header string, e.g. "Bearer eyJhbGciOi..."
     */
    public String resolveAuthorizationHeader() {
        // 1. Try to propagate incoming Authorization header
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
                if (authHeader != null && authHeader.trim().startsWith("Bearer ")) {
                    return authHeader.trim();
                }
            }
        } catch (Exception ex) {
            log.debug("Unable to extract caller authorization header: {}", ex.getMessage());
        }

        // 2. Fallback to generating an internal service token
        return generateInternalServiceToken();
    }

    /**
     * Generates a signed HS256 JWT for master-data-service with MPEDA_OFFICER privileges.
     */
    public String generateInternalServiceToken() {
        return buildInternalToken("[\"ROLE_MPEDA_OFFICER\"]", "MPEDA_OFFICER");
    }

    /**
     * Generates a short-lived signed HS256 JWT with ADMIN privileges. Use only for calls to
     * endpoints that require ADMIN / SUPER_ADMIN (e.g. Document-Service lookup by resourceId).
     */
    public String generateInternalAdminToken() {
        return buildInternalToken("[\"ROLE_ADMIN\"]", "ADMIN");
    }

    private String buildInternalToken(String rolesJsonArray, String stakeholderType) {
        try {
            String headerJson = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
            long now = Instant.now().getEpochSecond();
            long exp = now + 300; // 5 minutes validity
            String payloadJson = String.format(
                    "{\"sub\":\"master-data-service\",\"roles\":%s,\"stakeholderType\":\"%s\",\"iat\":%d,\"exp\":%d}",
                    rolesJsonArray, stakeholderType, now, exp
            );

            String headerB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
            String payloadB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));

            String signingInput = headerB64 + "." + payloadB64;
            Mac mac = Mac.getInstance("HmacSHA256");
            byte[] keyBytes = resolveSecretKeyBytes(this.secretKey);
            mac.init(new SecretKeySpec(keyBytes, "HmacSHA256"));
            byte[] signature = mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
            String signatureB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(signature);

            return "Bearer " + signingInput + "." + signatureB64;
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
            // fallback to utf8 bytes
        }
        return secret.trim().getBytes(StandardCharsets.UTF_8);
    }
}
