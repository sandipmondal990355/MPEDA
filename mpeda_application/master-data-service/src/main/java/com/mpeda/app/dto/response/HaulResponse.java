package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.HaulStatus;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Haul master record response")
public class HaulResponse {
    @Schema(description = "Unique identifier of the haul", example = "8d1f7789-7425-40de-944b-e07fc1f90ae8")
    private UUID id;

    @Schema(description = "Haul name", example = "Morning Haul 1")
    private String name;

    @Schema(description = "Trip UUID this haul belongs to", example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
    private UUID tripId;

    @Schema(description = "Haul number", example = "HAUL-2026-0001")
    private String haulNo;

    @Schema(description = "Fishing gear master UUID", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID gearId;

    @Schema(description = "Resolved fishing gear name", example = "Otter Trawl")
    private String gearName;

    @Schema(description = "Haul start timestamp in ISO-8601 format", example = "2026-11-03T06:30:00+05:30")
    private OffsetDateTime startedAt;

    @Schema(description = "Haul end timestamp in ISO-8601 format", example = "2026-11-03T09:45:00+05:30")
    private OffsetDateTime endedAt;

    @Schema(description = "FAO fishing area code", example = "FAO-51")
    private String areaCode;

    @Schema(description = "Haul lifecycle status (OPEN, CLOSED)", example = "OPEN")
    private HaulStatus status;
}
