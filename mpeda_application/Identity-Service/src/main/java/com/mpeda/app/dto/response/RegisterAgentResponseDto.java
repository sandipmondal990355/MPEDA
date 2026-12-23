package com.mpeda.app.dto.response;

import com.mpeda.app.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Response payload after linking an existing Agent or registering a new Agent under an Exporter")
public record RegisterAgentResponseDto(
        @Schema(description = "Unique internal entity identifier (UUID)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        UUID id,

        @Schema(description = "Unique Agent system user ID", example = "MPEDA-MOB-AG-2026-48192")
        String userId,

        @Schema(description = "Agent's first name", example = "Akash")
        String firstName,

        @Schema(description = "Agent's middle name", example = "")
        String middleName,

        @Schema(description = "Agent's last name", example = "Kamble")
        String lastName,

        @Schema(description = "Calculated full name", example = "Akash Kamble")
        String fullName,

        @Schema(description = "Registered mobile number", example = "9876543210")
        String mobileNumber,

        @Schema(description = "Registered email", example = "agent@example.com")
        String email,

        @Schema(description = "Exporter system user ID", example = "MPEDA-MOB-EX-2026-10394")
        String exporterUserId,

        @Schema(description = "Assigned role", example = "AGENT")
        String role,

        @Schema(description = "Account lifecycle status", example = "ACTIVE")
        UserStatus status,

        @Schema(description = "Mobile verification flag", example = "false")
        Boolean mobileVerified,

        @Schema(description = "Temporary default MPIN (populated only when a new Agent is created)", example = "1234")
        String defaultMpin,

        @Schema(description = "True if an existing Agent was linked; false if a new Agent was created", example = "false")
        Boolean linkedExisting,

        @Schema(description = "Instructions / success message")
        String message
) {}
