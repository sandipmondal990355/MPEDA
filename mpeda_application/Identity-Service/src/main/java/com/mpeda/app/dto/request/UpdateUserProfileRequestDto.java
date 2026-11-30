package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for authenticated user to update their personal profile information")
public record UpdateUserProfileRequestDto(
    @Schema(description = "* [REQUIRED] User's first name", requiredMode = Schema.RequiredMode.REQUIRED, example = "Akshay")
    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name cannot exceed 100 characters")
    String firstName,

    @Schema(description = "[OPTIONAL] User's middle name", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "Kumar")
    @Size(max = 100, message = "Middle name cannot exceed 100 characters")
    String middleName,

    @Schema(description = "* [REQUIRED] User's last name", requiredMode = Schema.RequiredMode.REQUIRED, example = "Singh")
    @NotBlank(message = "Last name is required")
    @Size(max = 100, message = "Last name cannot exceed 100 characters")
    String lastName,

    @Schema(description = "[OPTIONAL] Physical residential or office address", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "Industrial Area, Kochi, Kerala")
    @Size(max = 500, message = "Address cannot exceed 500 characters")
    String address
) {}

