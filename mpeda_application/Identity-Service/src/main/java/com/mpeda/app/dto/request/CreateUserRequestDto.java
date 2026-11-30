package com.mpeda.app.dto.request;

import com.mpeda.app.enums.AppLanguage;
import com.mpeda.app.enums.WebRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for Super Admin to create internal Web users")
public record CreateUserRequestDto(
    @Schema(description = "* [REQUIRED] First name", example = "Ramesh", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name cannot exceed 100 characters")
    String firstName,

    @Schema(description = "[OPTIONAL] Middle name", example = "")
    @Size(max = 100, message = "Middle name cannot exceed 100 characters")
    String middleName,

    @Schema(description = "* [REQUIRED] Last name", example = "Kumar", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Last name is required")
    @Size(max = 100, message = "Last name cannot exceed 100 characters")
    String lastName,

    @Schema(description = "* [REQUIRED] Email address", example = "ramesh@mpeda.gov.in", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 100, message = "Email cannot exceed 100 characters")
    String email,

    @Schema(description = "* [REQUIRED] 10-digit mobile number", example = "9876543210", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number must be a valid 10-digit number")
    String mobileNumber,

    @Schema(description = "* [REQUIRED] Web system role (SUPER_ADMIN, MPEDA_OFFICER, OPERATOR)", example = "MPEDA_OFFICER", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Role is required")
    WebRole role,

    @Schema(description = "[OPTIONAL] Preferred language (Defaults to ENGLISH)", example = "ENGLISH")
    AppLanguage language
) {}
