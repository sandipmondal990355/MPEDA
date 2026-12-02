package com.mpeda.app.dto;

import com.mpeda.app.enums.HaulStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Fishing haul details recorded under a vessel trip")
@Data
@Builder
public class HaulResponse {

    public HaulResponse() {
    }

    public HaulResponse(UUID id, UUID tripId, String haulNo, UUID gearId, OffsetDateTime startedAt, OffsetDateTime endedAt, String areaCode, HaulStatus status) {
        this.id = id;
        this.tripId = tripId;
        this.haulNo = haulNo;
        this.gearId = gearId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.areaCode = areaCode;
        this.status = status;
    }

    @Schema(description = "Unique identifier of the haul", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d")
    private UUID id;
    @Schema(description = "UUID of the parent trip", example = "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d")
    private UUID tripId;
    @Schema(description = "Haul number within the trip", example = "HAUL-001")
    private String haulNo;
    @Schema(description = "UUID of the fishing gear used", example = "8f4b2c10-9d3e-4a12-b8f0-123456789abc")
    private UUID gearId;
    @Schema(description = "Timestamp when the haul started", example = "2026-10-15T06:30:00Z")
    private OffsetDateTime startedAt;
    @Schema(description = "Timestamp when the haul ended, if closed", example = "2026-10-15T09:15:00Z")
    private OffsetDateTime endedAt;
    @Schema(description = "Fishing zone / FAO area code", example = "FAO-51-KL")
    private String areaCode;
    @Schema(description = "Current status of the haul (OPEN, CLOSED)", example = "OPEN")
    private HaulStatus status;
}