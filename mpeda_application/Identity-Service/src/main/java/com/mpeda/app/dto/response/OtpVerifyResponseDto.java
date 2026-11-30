package com.mpeda.app.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Response payload returned after successful OTP verification")
public class OtpVerifyResponseDto {

    @Schema(description = "Session verification token valid for 30 minutes to complete registration or password reset", example = "550e8400-e29b-41d4-a716-446655440000")
    private String sessionVerificationToken;

    @Schema(description = "Verified mobile number", example = "9876543210")
    private String mobileNumber;

    @Schema(description = "Verified email address (set only for email OTP verification)", example = "user@example.com")
    private String email;

    @Schema(description = "Token validity duration in minutes", example = "30")
    private Integer expiresInMinutes;
}
