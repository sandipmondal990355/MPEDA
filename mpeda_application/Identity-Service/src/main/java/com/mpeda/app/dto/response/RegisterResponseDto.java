package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Response returned after successful user registration, including short-lived onboarding token for KYC & Vessel registration")
public record RegisterResponseDto(
    @Schema(description = "Primary key ID from users table (UUID)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    UUID id,

    @Schema(description = "Temporary 1-hour registration token to authenticate KYC document upload and vessel registration")
    String registrationToken
) {}
