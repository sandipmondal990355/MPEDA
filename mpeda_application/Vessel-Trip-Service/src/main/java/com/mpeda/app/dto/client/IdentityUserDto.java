package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.UUID;

/** User as returned by Identity-Service (/api/v1/user-management/{id}). */
@Schema(description = "User profile details fetched from Identity-Service")
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class IdentityUserDto {
    @Schema(description = "User UUID", example = "2a4e8c10-6b2d-4f9e-8c11-9b8a7c6d5e4f")
    private UUID id;
    @Schema(description = "First name", example = "Ramesh")
    private String firstName;
    @Schema(description = "Middle name", example = "Kumar")
    private String middleName;
    @Schema(description = "Last name", example = "Nair")
    private String lastName;
    @Schema(description = "Full display name", example = "Ramesh Kumar Nair")
    private String fullName;
    @Schema(description = "Registered mobile number", example = "+919876543210")
    private String mobileNumber;
}
