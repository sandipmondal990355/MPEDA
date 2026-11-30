package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Web authentication response payload containing JWT tokens, web login flag, and profile")
public record WebLoginResponseDto(
        @Schema(description = "JWT Access Token for Web authorization", example = "eyJhbGciOiJIUzUxMiJ9...")
        String accessToken,

        @Schema(description = "JWT Refresh Token for Web", example = "eyJhbGciOiJIUzUxMiJ9...")
        String refreshToken,

        @Schema(description = "Token type scheme", example = "Bearer")
        String tokenType,

        @Schema(description = "Access token lifetime duration in seconds", example = "28800")
        long expiresIn,

        @Schema(description = "Flag identifying this session as a Web Login", example = "true")
        Boolean isWebLogin,

        @Schema(description = "Authenticated Web user profile details")
        WebUserResponseDto user
) {
}
