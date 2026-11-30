package com.mpeda.app.dto.request;

import com.mpeda.app.enums.WebRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for Super Admin to update Web user details and role")
public record UpdateWebUserAdminRequestDto(
    @Schema(description = "* [REQUIRED] User's first name", requiredMode = Schema.RequiredMode.REQUIRED, example = "Ramesh")
    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name cannot exceed 100 characters")
    String firstName,

    @Schema(description = "[OPTIONAL] User's middle name", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "Kumar")
    @Size(max = 100, message = "Middle name cannot exceed 100 characters")
    String middleName,

    @Schema(description = "* [REQUIRED] User's last name", requiredMode = Schema.RequiredMode.REQUIRED, example = "Sharma")
    @NotBlank(message = "Last name is required")
    @Size(max = 100, message = "Last name cannot exceed 100 characters")
    String lastName,

    @Schema(description = "* [REQUIRED] Assigned Web role (SUPER_ADMIN, MPEDA_OFFICER, OPERATOR)", requiredMode = Schema.RequiredMode.REQUIRED, example = "MPEDA_OFFICER")
    @NotNull(message = "Web role is required")
    WebRole role,

    @Schema(description = "[OPTIONAL] Physical or office address", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "MPEDA Regional Office, Kochi, Kerala")
    @Size(max = 500, message = "Address cannot exceed 500 characters")
    String address,

    @Schema(description = "[OPTIONAL] Organization details or department", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "Capture Fisheries Division")
    @Size(max = 255, message = "Organization details cannot exceed 255 characters")
    String organizationDetails,

    @Schema(description = "[OPTIONAL] Preferred language (e.g. ENGLISH, HINDI)", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "ENGLISH")
    String language
) {}

