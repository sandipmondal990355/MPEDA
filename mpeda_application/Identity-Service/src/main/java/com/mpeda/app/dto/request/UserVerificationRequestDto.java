package com.mpeda.app.dto.request;

import com.mpeda.app.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for MPEDA Officer to verify, approve or reject user registration")
public record UserVerificationRequestDto(
    @Schema(description = "New user status (ACTIVE to approve, REJECTED to reject)", example = "ACTIVE", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Status is required (ACTIVE or REJECTED)")
    UserStatus status,

    @Schema(description = "Remarks or rejection reason (Mandatory if status is REJECTED)", example = "Document verified successfully or Invalid license copy uploaded")
    @Size(max = 500, message = "Comment must not exceed 500 characters")
    String comment
) {
}
