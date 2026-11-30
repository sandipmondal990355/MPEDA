package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Mobile role details response")
public record RoleResponseDto(
    @Schema(description = "Unique Role ID (UUID)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    UUID id,

    @Schema(description = "Role Name", example = "VESSEL_OPERATOR")
    String name,

    @Schema(description = "Role Description", example = "Vessel Operator / Owner")
    String description,

    @Schema(description = "Whether the role is active", example = "true")
    Boolean isActive
) {}

