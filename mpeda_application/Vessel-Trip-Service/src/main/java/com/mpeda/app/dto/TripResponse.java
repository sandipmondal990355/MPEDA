package com.mpeda.app.dto;

import com.mpeda.app.enums.TripStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Detailed vessel trip response including departure, expected return, arrival, and GPS coordinates")
@Data
@Builder
public class TripResponse {

    public TripResponse() {
    }

    public TripResponse(UUID id, String tripNo, UUID vesselId, UUID masterUserId,String captainName, UUID departurePortId, OffsetDateTime departureAt, OffsetDateTime arrivalAt, TripStatus status, String fishingAreaCode, OffsetDateTime createdAt, OffsetDateTime updatedAt, OffsetDateTime expectedReturnAt, LocalTime departureTime, Integer crewMemberSize, BigDecimal departureLatitude, BigDecimal departureLongitude, BigDecimal arrivalLatitude, BigDecimal arrivalLongitude) {
        this.id = id;
        this.tripNo = tripNo;
        this.vesselId = vesselId;
        this.masterUserId = masterUserId;
        this.captainName = captainName;
        this.departurePortId = departurePortId;
        this.departureAt = departureAt;
        this.arrivalAt = arrivalAt;
        this.status = status;
        this.fishingAreaCode = fishingAreaCode;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.expectedReturnAt = expectedReturnAt;
        this.departureTime = departureTime;
        this.crewMemberSize = crewMemberSize;
        this.departureLatitude = departureLatitude;
        this.departureLongitude = departureLongitude;
        this.arrivalLatitude = arrivalLatitude;
        this.arrivalLongitude = arrivalLongitude;
    }

    @Schema(description = "Unique identifier of the trip", example = "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d")
    private UUID id;
    @Schema(description = "Generated human-readable trip number (TRP-YYYYMMDD-XXXXXX)", example = "TRP-20261015-A1B2C3")
    private String tripNo;
    @Schema(description = "UUID of the fishing vessel", example = "7f1c2a90-3b6e-4c1d-9a55-0a1b2c3d4e5f")
    private UUID vesselId;
    @Schema(description = "UUID of the vessel master / captain user", example = "2a4e8c10-6b2d-4f9e-8c11-9b8a7c6d5e4f")
    private UUID masterUserId;
    @Schema(description = "Full name of the captain/skipper", example = "Ramesh Nair")
    private String captainName;
    @Schema(description = "UUID of the departure harbour/port", example = "5d2e9a40-1c7b-4e8a-9f33-112233445566")
    private UUID departurePortId;
    @Schema(description = "Actual departure timestamp", example = "2026-10-15T05:00:00Z")
    private OffsetDateTime departureAt;
    @Schema(description = "Actual arrival timestamp at port (null until arrival is recorded)", example = "2026-10-16T14:30:00Z")
    private OffsetDateTime arrivalAt;
    @Schema(description = "Current trip lifecycle status (DRAFT, ACTIVE, ARRIVED, CLOSED, CANCELLED)", example = "ACTIVE")
    private TripStatus status;
    @Schema(description = "Fishing area / FAO zone code, if set", example = "FAO-51-KL")
    private String fishingAreaCode;
    @Schema(description = "Record creation timestamp", example = "2026-10-15T05:00:02Z")
    private OffsetDateTime createdAt;
    @Schema(description = "Record last update timestamp", example = "2026-10-16T14:30:01Z")
    private OffsetDateTime updatedAt;
    @Schema(description = "Expected return timestamp declared at departure", example = "2026-10-17T18:00:00Z")
    private OffsetDateTime expectedReturnAt;
    @Schema(description = "Local departure wall-clock time (HH:mm:ss)", type = "string", format = "time", example = "10:30:00")
    private LocalTime departureTime;
    @Schema(description = "Total crew members onboard including captain", example = "8")
    private Integer crewMemberSize;
    @Schema(description = "Departure GPS latitude captured from TRIP_STARTED event", example = "9.967120")
    private BigDecimal departureLatitude;
    @Schema(description = "Departure GPS longitude captured from TRIP_STARTED event", example = "76.245680")
    private BigDecimal departureLongitude;
    @Schema(description = "Arrival GPS latitude captured from TRIP_COMPLETED event (null until ARRIVED)", example = "9.967120")
    private BigDecimal arrivalLatitude;
    @Schema(description = "Arrival GPS longitude captured from TRIP_COMPLETED event (null until ARRIVED)", example = "76.245680")
    private BigDecimal arrivalLongitude;
}