package com.mpeda.app.dto.response;

import com.mpeda.app.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Schema(description = "Web user profile and details response")
public record WebUserResponseDto(
        @Schema(description = "Unique internal entity identifier (UUID)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        UUID id,

        @Schema(description = "Unique system user ID", example = "MPEDA-SA-2026-00001")
        String userId,

        @Schema(description = "User's first name", example = "John")
        String firstName,

        @Schema(description = "User's middle name", example = "")
        String middleName,

        @Schema(description = "User's last name", example = "Doe")
        String lastName,

        @Schema(description = "Calculated full name", example = "John Doe")
        String fullName,

        @Schema(description = "Registered email address", example = "user@mpeda.gov.in")
        String email,

        @Schema(description = "Email verification status flag", example = "false")
        Boolean emailVerified,

        @Schema(description = "Registered mobile number", example = "9876543210")
        String mobileNumber,

        @Schema(description = "Mobile verification status flag", example = "true")
        Boolean mobileVerified,

        @ArraySchema(
                arraySchema = @Schema(description = "Assigned web user role names", example = "[\"SUPER_ADMIN\"]"),
                schema = @Schema(description = "Assigned web role name", example = "SUPER_ADMIN")
        )
        Set<String> roles,

        @Schema(description = "Office or physical address", example = "MPEDA Office, Kochi, Kerala")
        String address,

        @Schema(description = "Organization or department details", example = "Marine Products Export Development Authority")
        String organizationDetails,

        @Schema(description = "Account lifecycle status (ACTIVE, BLOCKED, INACTIVE)", example = "ACTIVE")
        UserStatus status,

        @Schema(description = "Preferred language code", example = "en")
        String language,

        @Schema(description = "Account creation timestamp")
        LocalDateTime createdAt,

        @Schema(description = "Account last update timestamp")
        LocalDateTime updatedAt
) {
}

