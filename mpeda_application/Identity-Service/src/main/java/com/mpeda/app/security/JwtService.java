package com.mpeda.app.security;

import com.mpeda.app.entity.User;
import com.mpeda.app.entity.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Service
public class JwtService {

    @Value("${application.jwt.secret}")
    private String secretKey;

    @Value("${application.jwt.access-token-expiration-ms}")
    private long jwtExpiration;

    @Value("${application.jwt.refresh-token-expiration-ms}")
    private long refreshExpiration;

    @Value("${application.jwt.registration-token-expiration-ms:3600000}")
    private long registrationTokenExpiration;

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    public String generateAccessToken(User user) {
        return generateAccessToken(user, Collections.emptyMap());
    }

    public String generateAccessToken(User user, Map<String, Object> additionalClaims) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("id", user.getId().toString());
        extraClaims.put("userId", user.getUserId());
        extraClaims.put("email", user.getEmail());
        extraClaims.put("mobileNumber", user.getMobileNumber());

        List<String> roleNames = user.getUserRoles() != null
                ? user.getUserRoles().stream()
                        .filter(UserRole::getIsActive)
                        .map(ur -> ur.getRole().getName())
                        .toList()
                : Collections.emptyList();

        extraClaims.put("roles", roleNames);
        if (!roleNames.isEmpty()) {
            extraClaims.put("role", roleNames.get(0));
            extraClaims.put("stakeholderType", roleNames.get(0));
        }

        extraClaims.put("status", user.getStatus().name());
        extraClaims.put("tokenType", "ACCESS");

        if (additionalClaims != null && !additionalClaims.isEmpty()) {
            extraClaims.putAll(additionalClaims);
        }

        String subject = user.getUserId() != null && !user.getUserId().isBlank()
                ? user.getUserId()
                : (user.getEmail() != null && !user.getEmail().isBlank() ? user.getEmail() : user.getMobileNumber());

        return buildToken(extraClaims, subject, jwtExpiration);
    }

    public String generateRefreshToken(User user) {
        return generateRefreshToken(user, Collections.emptyMap());
    }

    public String generateRefreshToken(User user, Map<String, Object> additionalClaims) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("id", user.getId().toString());
        extraClaims.put("userId", user.getUserId());
        extraClaims.put("tokenType", "REFRESH");

        if (additionalClaims != null && !additionalClaims.isEmpty()) {
            extraClaims.putAll(additionalClaims);
        }

        String subject = user.getUserId() != null && !user.getUserId().isBlank()
                ? user.getUserId()
                : (user.getEmail() != null && !user.getEmail().isBlank() ? user.getEmail() : user.getMobileNumber());

        return buildToken(extraClaims, subject, refreshExpiration);
    }

    public String generateRegistrationToken(User user) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("id", user.getId().toString());
        extraClaims.put("userId", user.getUserId());
        extraClaims.put("email", user.getEmail());
        extraClaims.put("mobileNumber", user.getMobileNumber());

        List<String> roleNames = user.getUserRoles() != null
                ? user.getUserRoles().stream()
                        .filter(UserRole::getIsActive)
                        .map(ur -> ur.getRole().getName())
                        .toList()
                : Collections.emptyList();

        extraClaims.put("roles", roleNames);
        if (!roleNames.isEmpty()) {
            extraClaims.put("role", roleNames.get(0));
            extraClaims.put("stakeholderType", roleNames.get(0));
        }

        extraClaims.put("status", user.getStatus().name());
        extraClaims.put("tokenType", "ACCESS");

        String subject = user.getUserId() != null && !user.getUserId().isBlank()
                ? user.getUserId()
                : (user.getEmail() != null && !user.getEmail().isBlank() ? user.getEmail() : user.getMobileNumber());

        return buildToken(extraClaims, subject, registrationTokenExpiration);
    }

    public String generateWebAccessToken(User user) {
        return generateAccessToken(user, Map.of("isWebLogin", true));
    }

    public String generateWebRefreshToken(User user) {
        return generateRefreshToken(user, Map.of("isWebLogin", true));
    }

    public long getJwtExpiration() {
        return jwtExpiration;
    }

    public long getJwtExpirationSeconds() {
        return jwtExpiration / 1000;
    }

    public long getRegistrationTokenExpirationSeconds() {
        return registrationTokenExpiration / 1000;
    }

    private String buildToken(Map<String, Object> extraClaims, String subject, long expiration) {
        return Jwts.builder()
                .claims(extraClaims)
                .subject(subject)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSignInKey())
                .compact();
    }

    public boolean isTokenValid(String token) {
        try {
            return !isTokenExpired(token);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isTokenValid(String token, String username) {
        try {
            final String extractedUsername = extractUsername(token);
            return (extractedUsername.equals(username)) && !isTokenExpired(token);
        } catch (Exception e) {
            return false;
        }
    }

    public String extractUserIdFromToken(String token) {
        return extractClaim(token, claims -> claims.get("id", String.class));
    }

    public String extractTokenType(String token) {
        return extractClaim(token, claims -> claims.get("tokenType", String.class));
    }

    public boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSignInKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
