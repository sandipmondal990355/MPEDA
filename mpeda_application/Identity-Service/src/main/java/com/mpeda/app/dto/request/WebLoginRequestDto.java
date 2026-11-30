package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request payload for Web Application login using Email/Mobile and Password")
public record WebLoginRequestDto(
    @Schema(description = "* [REQUIRED] Registered Mobile Number or Email", example = "9999999999", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Identifier (Mobile Number or Email) is required")
    String identifier,

    @Schema(description = "* [REQUIRED] Web Login Password", example = "Password@123", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Password is required")
    String password
) {}

