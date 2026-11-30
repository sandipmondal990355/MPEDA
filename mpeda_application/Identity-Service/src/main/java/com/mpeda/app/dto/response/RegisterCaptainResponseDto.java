package com.mpeda.app.dto.response;

import com.mpeda.app.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Response payload after successful Captain registration by Vessel Operator")
public record RegisterCaptainResponseDto(
    @Schema(description = "Unique internal entity identifier (UUID)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    UUID id,

    @Schema(description = "Unique Captain system user ID", example = "MPEDA-CP-2026-48192")
    String userId,

    @Schema(description = "Captain's first name", example = "Suresh")
    String firstName,

    @Schema(description = "Captain's middle name", example = "")
    String middleName,

    @Schema(description = "Captain's last name", example = "Nair")
    String lastName,

    @Schema(description = "Calculated full name", example = "Suresh Nair")
    String fullName,

    @Schema(description = "Registered mobile number", example = "9876543210")
    String mobileNumber,

    @Schema(description = "Vessel Operator / Owner system user ID", example = "MPEDA-VO-2026-10394")
    String ownerUserId,

    @Schema(description = "Assigned role", example = "CAPTAIN")
    String role,

    @Schema(description = "Account lifecycle status", example = "ACTIVE")
    UserStatus status,

    @Schema(description = "Mobile verification flag (false until first login MPIN reset)", example = "false")
    Boolean mobileVerified,

    @Schema(description = "Temporary default MPIN", example = "1234")
    String defaultMpin,

    @Schema(description = "Instructions / success message", example = "Captain registered successfully. Captain must login with default MPIN 1234 and verify mobile OTP to reset MPIN.")
    String message
) {}

