package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(description = "Request payload to reset MPIN using session verification token")
public record ResetMpinRequestDto(
    @Schema(description = "* [REQUIRED] Session verification token received after successful mobile OTP verification", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Session verification token is required")
    String sessionVerificationToken,

    @Schema(description = "* [REQUIRED] New 4-digit numeric MPIN", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "New MPIN is required")
    @Pattern(regexp = "^[0-9]{4}$", message = "New MPIN must be exactly 4 digits")
    String newMpin,

    @Schema(description = "* [REQUIRED] Confirmation of new 4-digit numeric MPIN (must match new MPIN)", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Confirm MPIN is required")
    @Pattern(regexp = "^[0-9]{4}$", message = "Confirm MPIN must be exactly 4 digits")
    String confirmMpin
) {}
