package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

@Schema(description = "Request payload for one-time initial MPIN setup after registration")
public record SetInitialMpinRequestDto(
    @Schema(description = "* [REQUIRED] User ID (UUID) returned from registration", requiredMode = Schema.RequiredMode.REQUIRED, example = "")
    @NotNull(message = "User ID is required")
    UUID id,

    @Schema(description = "* [REQUIRED] 4-digit numeric MPIN", requiredMode = Schema.RequiredMode.REQUIRED, example = "")
    @NotBlank(message = "MPIN is required")
    @Pattern(regexp = "^[0-9]{4}$", message = "MPIN must be exactly 4 digits")
    String mpin,

    @Schema(description = "* [REQUIRED] Confirm 4-digit numeric MPIN", requiredMode = Schema.RequiredMode.REQUIRED, example = "")
    @NotBlank(message = "Confirm MPIN is required")
    @Pattern(regexp = "^[0-9]{4}$", message = "Confirm MPIN must be exactly 4 digits")
    String confirmMpin
) {}
