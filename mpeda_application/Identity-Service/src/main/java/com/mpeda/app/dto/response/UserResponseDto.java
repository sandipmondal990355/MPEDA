package com.mpeda.app.dto.response;

import com.mpeda.app.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Schema(description = "User profile response details")
public record UserResponseDto(
        @Schema(description = "Unique internal entity identifier (UUID)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        UUID id,

        @Schema(description = "Unique system user ID", example = "SA-2026-00001")
        String userId,

        @Schema(description = "User's first name", example = "Akshay")
        String firstName,

        @Schema(description = "User's middle name", example = "Kumar")
        String middleName,

        @Schema(description = "User's last name", example = "Singh")
        String lastName,

        @Schema(description = "Calculated full name", example = "Akshay Kumar Singh")
        String fullName,

        @Schema(description = "Registered email address", example = "akshay@example.com")
        String email,

        @Schema(description = "Email verification status flag", example = "false")
        Boolean emailVerified,

        @Schema(description = "Registered mobile number", example = "9876543210")
        String mobileNumber,

        @Schema(description = "Mobile verification status flag", example = "true")
        Boolean mobileVerified,

        @ArraySchema(
                arraySchema = @Schema(description = "Assigned user role names", example = "[\"VESSEL_OPERATOR\"]"),
                schema = @Schema(description = "Assigned role name", example = "VESSEL_OPERATOR")
        )
        Set<String> roles,

        @Schema(description = "Official registration or license number", example = "REG-MPEDA-2026-001")
        String registrationNumber,

        @Schema(description = "Home port / harbor ID (for Agent)", example = "4ba85f64-5717-4562-b3fc-2c963f66afa7")
        String homePort,

        @Schema(description = "Home port / harbour details from harbours table (null if not set or not found)")
        HarbourDetailsDto homePortDetails,

        @Schema(description = "Physical address", example = "Industrial Area, Kochi")
        String address,

        @Schema(description = "Organization details", example = "Kochi Marine Exports")
        String organizationDetails,

        @Schema(description = "Account approval and lifecycle status (PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE)", example = "PENDING")
        UserStatus status,

        @Schema(description = "Preferred application language code", example = "EN")
        String language,

        @Schema(description = "Status of registration review", example = "PENDING_APPROVAL")
        String registrationStatus,

        @Schema(description = "Account creation timestamp")
        LocalDateTime createdAt,

        @Schema(description = "Account last update timestamp")
        LocalDateTime updatedAt
) {
}
