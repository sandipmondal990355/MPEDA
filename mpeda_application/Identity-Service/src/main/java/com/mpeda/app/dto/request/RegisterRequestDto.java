package com.mpeda.app.dto.request;

import com.mpeda.app.enums.AppLanguage;
import com.mpeda.app.enums.MobileRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for new stakeholder user registration. Fields marked with * are required.")
public record RegisterRequestDto(
    @Schema(description = "* [REQUIRED] Session verification token obtained after mobile OTP verification", requiredMode = Schema.RequiredMode.REQUIRED, example = "")
    @NotBlank(message = "Session verification token is required")
    String sessionVerificationToken,

    @Schema(description = "* [REQUIRED] User's first name", requiredMode = Schema.RequiredMode.REQUIRED, example = "")
    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name cannot exceed 100 characters")
    String firstName,

    @Schema(description = "[OPTIONAL] User's middle name", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "")
    @Size(max = 100, message = "Middle name cannot exceed 100 characters")
    String middleName,

    @Schema(description = "* [REQUIRED] User's last name", requiredMode = Schema.RequiredMode.REQUIRED, example = "")
    @NotBlank(message = "Last name is required")
    @Size(max = 100, message = "Last name cannot exceed 100 characters")
    String lastName,

    @Schema(description = "* [REQUIRED] 10-digit mobile number (must match verified mobile)", requiredMode = Schema.RequiredMode.REQUIRED, example = "")
    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number must be a valid 10-digit number")
    String mobileNumber,

    @Schema(description = "* [REQUIRED] Unique email address", requiredMode = Schema.RequiredMode.REQUIRED, example = "")
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 100, message = "Email cannot exceed 100 characters")
    String email,

    @Schema(description = "* [REQUIRED] Mobile role / Stakeholder type (VESSEL_OPERATOR, AGENT, EXPORTER, PROCESSING_UNIT)", requiredMode = Schema.RequiredMode.REQUIRED, example = "")
    @NotNull(message = "Stakeholder type is required")
    MobileRole stakeholderType,

    @Schema(description = "* [REQUIRED] Preferred application language (ENGLISH, HINDI, TELUGU, TAMIL, MALAYALAM, BENGALI, GUJARATI, MARATHI, ODIA, KANNADA)", requiredMode = Schema.RequiredMode.REQUIRED, example = "")
    @NotNull(message = "Language is required")
    AppLanguage language,

    @Schema(description = "[CONDITIONAL] Registration number (* Mandatory for VESSEL_OPERATOR)", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "")
    @Size(max = 100, message = "Registration number cannot exceed 100 characters")
    String registrationNumber,

    @Schema(description = "[CONDITIONAL] Home port (* Mandatory for AGENT)", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "Kochi")
    @Size(max = 100, message = "Home port cannot exceed 100 characters")
    String homePort
) {}
