package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(description = "Request payload to initiate forgot password via registered mobile number")
public record ForgotPasswordRequestDto(
    @Schema(description = "* [REQUIRED] Registered 10-digit mobile number", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number must be a valid 10-digit number")
    String mobileNumber
) {
}
