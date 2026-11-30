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

    @Schema(description = "Haul name", example = "Morning Haul 1")
    @NotBlank(message = "Haul name is required")
    @Size(max = 150, message = "Haul name must not exceed 150 characters")
    private String name;

    @Schema(description = "Trip ID this haul belongs to", example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
    private UUID tripId;

    @Schema(description = "Haul number", example = "HAUL-2026-0001")
    @NotBlank(message = "Haul number is required")
    @Size(max = 50, message = "Haul number must not exceed 50 characters")
    private String haulNo;

    @Schema(description = "Fishing gear master ID", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID gearId;

    @Schema(description = "Haul start time", example = "2026-11-03T06:30:00+05:30")
    private OffsetDateTime startedAt;

    @Schema(description = "Haul end time", example = "2026-11-03T09:45:00+05:30")
    private OffsetDateTime endedAt;

    @Schema(description = "Fishing area code", example = "FAO-51")
    @Size(max = 50, message = "Area code must not exceed 50 characters")
    private String areaCode;

    @Schema(description = "Haul status (defaults to OPEN)", example = "OPEN", allowableValues = {"OPEN", "CLOSED"})
    @Builder.Default
    private HaulStatus status = HaulStatus.OPEN;
}
