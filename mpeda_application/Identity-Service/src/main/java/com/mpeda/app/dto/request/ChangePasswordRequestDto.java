package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for authenticated user to change password")
public record ChangePasswordRequestDto(
    @Schema(description = "* [REQUIRED] Current password", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Current password is required")
    String currentPassword,

    @Schema(description = "* [REQUIRED] New password (minimum 6 characters)", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "New password is required")
    @Size(min = 6, max = 50, message = "Password must be between 6 and 50 characters")
    String newPassword,

    @Schema(description = "* [REQUIRED] Confirmation of new password", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Confirm password is required")
    @Size(min = 6, max = 50, message = "Password must be between 6 and 50 characters")
    String confirmPassword
) {}
