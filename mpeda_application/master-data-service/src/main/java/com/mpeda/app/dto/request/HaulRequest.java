package com.mpeda.app.dto.request;

import com.mpeda.app.entity.enums.HaulStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for creating or updating a haul")
public class HaulRequest {

    @Schema(description = "* [REQUIRED] Haul name (max 150 chars)", example = "Morning Haul 1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Haul name is required")
    @Size(max = 150, message = "Haul name must not exceed 150 characters")
    private String name;

    @Schema(description = "[OPTIONAL] UUID of the trip this haul belongs to", example = "7c9e6679-7425-40de-944b-e07fc1f90ae7", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private UUID tripId;

    @Schema(description = "* [REQUIRED] Unique haul number within trip/vessel workflow (max 50 chars)", example = "HAUL-2026-0001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Haul number is required")
    @Size(max = 50, message = "Haul number must not exceed 50 characters")
    private String haulNo;

    @Schema(description = "[OPTIONAL] Fishing gear master UUID (fetch valid IDs from GET /api/v1/gears)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private UUID gearId;

    @Schema(description = "[OPTIONAL] Haul start timestamp in ISO-8601 format", example = "2026-11-03T06:30:00+05:30", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private OffsetDateTime startedAt;

    @Schema(description = "[CONDITIONAL] Haul end timestamp in ISO-8601 format (must not be before startedAt when both are provided)", example = "2026-11-03T09:45:00+05:30", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private OffsetDateTime endedAt;

    @Schema(description = "[OPTIONAL] FAO fishing area code (max 50 chars)", example = "FAO-51", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 50, message = "Area code must not exceed 50 characters")
    private String areaCode;

    @Schema(description = "[OPTIONAL] Haul lifecycle status (Allowed: OPEN, CLOSED; defaults to OPEN)", example = "OPEN", allowableValues = {"OPEN", "CLOSED"}, requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Builder.Default
    private HaulStatus status = HaulStatus.OPEN;
}
