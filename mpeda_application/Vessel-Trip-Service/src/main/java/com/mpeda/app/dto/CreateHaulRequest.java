package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Request payload to log a new fishing haul under an ACTIVE vessel trip")
@Data
public class CreateHaulRequest {

    public CreateHaulRequest() {
    }

    @Schema(
            description = "* [REQUIRED] Unique haul identifier/number within the trip (max 50 chars)",
            example = "HAUL-001",
            requiredMode = Schema.RequiredMode.REQUIRED,
            maxLength = 50
    )
    @NotBlank
    @Size(max = 50)
    private String haulNo;

    @Schema(
            description = "[OPTIONAL] UUID of the fishing gear used for this haul (from Master-Data-Service)",
            example = "8f4b2c10-9d3e-4a12-b8f0-123456789abc",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private UUID gearId;

    @Schema(
            description = "* [REQUIRED] Timestamp when the haul started (ISO-8601 UTC/offset date-time; must not be before trip departure)",
            example = "2026-10-15T06:30:00Z",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private OffsetDateTime startedAt;

    @Schema(
            description = "[OPTIONAL] Fishing zone / FAO area code where the haul took place (max 50 chars)",
            example = "FAO-51-KL",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            maxLength = 50
    )
    @Size(max = 50)
    private String areaCode;
}