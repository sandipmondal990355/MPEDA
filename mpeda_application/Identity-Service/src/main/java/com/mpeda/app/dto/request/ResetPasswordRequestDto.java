package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload to reset password using session verification token")
public record ResetPasswordRequestDto(
    @Schema(description = "* [REQUIRED] Session verification token received after successful mobile OTP verification", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Session verification token is required")
    String sessionVerificationToken,

    @Schema(description = "* [REQUIRED] New password (minimum 6 characters)", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "New password is required")
    @Size(min = 6, max = 50, message = "Password must be between 6 and 50 characters")
    String newPassword,

    @Schema(description = "* [REQUIRED] Confirmation of new password (must match new password)", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Confirm password is required")
    @Size(min = 6, max = 50, message = "Password must be between 6 and 50 characters")
    String confirmPassword
) {}
