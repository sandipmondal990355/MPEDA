package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Recorded GPS coordinate ping associated with a fishing haul")
@Data
@Builder
public class GpsPointResponse {

    public GpsPointResponse() {
    }

    public GpsPointResponse(UUID id, UUID haulId, BigDecimal latitude, BigDecimal longitude, OffsetDateTime capturedAt, BigDecimal accuracyMeters) {
        this.id = id;
        this.haulId = haulId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.capturedAt = capturedAt;
        this.accuracyMeters = accuracyMeters;
    }

    @Schema(description = "Unique identifier of the GPS point", example = "c7d8e9f0-1234-4abc-9def-0123456789ab")
    private UUID id;
    @Schema(description = "UUID of the parent haul", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d")
    private UUID haulId;
    @Schema(description = "GPS latitude in decimal degrees", example = "9.931233")
    private BigDecimal latitude;
    @Schema(description = "GPS longitude in decimal degrees", example = "76.267304")
    private BigDecimal longitude;
    @Schema(description = "Timestamp when the GPS reading was captured", example = "2026-10-15T07:15:00Z")
    private OffsetDateTime capturedAt;
    @Schema(description = "Horizontal accuracy in meters, if reported", example = "4.50")
    private BigDecimal accuracyMeters;
}