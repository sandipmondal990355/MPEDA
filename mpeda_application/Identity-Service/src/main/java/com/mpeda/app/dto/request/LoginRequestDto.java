package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(description = "Request payload for Mobile Application login using registered Mobile Number or Email and 4-digit numeric MPIN")
public record LoginRequestDto(
    @Schema(description = "* [REQUIRED] Registered Mobile Number or Email", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Identifier (Mobile Number or Email) is required")
    String identifier,

    @Schema(description = "* [REQUIRED] 4-digit numeric MPIN", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "MPIN is required")
    @Pattern(regexp = "^[0-9]{4}$", message = "MPIN must be exactly 4 digits")
    String mpin
) {}
