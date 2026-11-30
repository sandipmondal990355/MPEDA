package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Authentication response payload containing JWT tokens and user profile")
public record LoginResponseDto(
    @Schema(description = "JWT Access Token for authorization", example = "eyJhbGciOiJIUzUxMiJ9...")
    String accessToken,

    @Schema(description = "JWT Refresh Token to obtain new access tokens", example = "eyJhbGciOiJIUzUxMiJ9...")
    String refreshToken,

    @Schema(description = "Token type scheme", example = "Bearer")
    String tokenType,

    @Schema(description = "Access token lifetime duration in seconds", example = "900")
    long expiresIn,

    @Schema(description = "Authenticated user profile details")
    UserResponseDto user
) {}
