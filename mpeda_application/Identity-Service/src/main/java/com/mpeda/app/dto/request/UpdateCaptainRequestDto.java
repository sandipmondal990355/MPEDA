package com.mpeda.app.dto.request;

import com.mpeda.app.enums.AppLanguage;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for a Vessel Operator to edit details of a Captain under their fleet")
public record UpdateCaptainRequestDto(
    @Schema(description = "* [REQUIRED] Captain's first name", requiredMode = Schema.RequiredMode.REQUIRED, example = "Suresh")
    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name cannot exceed 100 characters")
    String firstName,

    @Schema(description = "[OPTIONAL] Captain's middle name", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "")
    @Size(max = 100, message = "Middle name cannot exceed 100 characters")
    String middleName,

    @Schema(description = "* [REQUIRED] Captain's last name", requiredMode = Schema.RequiredMode.REQUIRED, example = "Nair")
    @NotBlank(message = "Last name is required")
    @Size(max = 100, message = "Last name cannot exceed 100 characters")
    String lastName,

    @Schema(description = "* [REQUIRED] Captain's 10-digit mobile number", requiredMode = Schema.RequiredMode.REQUIRED, example = "9876543210")
    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number must be a valid 10-digit number")
    String mobileNumber,

    @Schema(description = "[OPTIONAL] Captain's email address", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "suresh.nair@example.com")
    @Email(message = "Invalid email format")
    @Size(max = 100, message = "Email cannot exceed 100 characters")
    String email,

    @Schema(description = "[OPTIONAL] Captain's physical address", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "Harbour Road, Kochi, Kerala")
    @Size(max = 500, message = "Address cannot exceed 500 characters")
    String address,

    @Schema(description = "[OPTIONAL] Preferred language", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "ENGLISH")
    AppLanguage language
) {}
