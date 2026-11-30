package com.mpeda.app.dto.request;

import com.mpeda.app.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Request payload for Super Admin to update Web user account status")
public record UpdateWebUserStatusRequestDto(
    @Schema(description = "* [REQUIRED] Account status (ACTIVE, INACTIVE, BLOCKED)", requiredMode = Schema.RequiredMode.REQUIRED, example = "INACTIVE")
    @NotNull(message = "Account status is required")
    UserStatus status
) {}

