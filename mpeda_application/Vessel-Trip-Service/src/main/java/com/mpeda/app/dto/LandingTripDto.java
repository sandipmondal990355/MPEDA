package com.mpeda.app.dto;

import com.mpeda.app.enums.ArrivalScheduleStatus;
import com.mpeda.app.enums.TripStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

/** One landed trip: trip + vessel (Master-Data) + master/captain name (Identity). */
@Schema(description = "Single landed trip record enriched with vessel metadata from Master-Data-Service")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LandingTripDto {
    @Schema(description = "UUID of the landed trip", example = "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d")
    private UUID tripId;
    @Schema(description = "Human-readable trip reference number", example = "TRP-20261015-A1B2C3")
    private String tripNo;
    @Schema(description = "Trip status (ARRIVED or CLOSED)", example = "ARRIVED")
    private TripStatus status;

    @Schema(description = "UUID of the vessel", example = "7f1c2a90-3b6e-4c1d-9a55-0a1b2c3d4e5f")
    private UUID vesselId;
    @Schema(description = "Vessel name from Master-Data-Service (null if lookup failed)", example = "MV Sagar Queen")
    private String vesselName;
    @Schema(description = "Vessel registration number from Master-Data-Service", example = "IND-KL-07-MM-1042")
    private String registrationNo;
    @Schema(description = "Vessel radio call sign from Master-Data-Service", example = "VT2345")
    private String callSign;
    @Schema(description = "Vessel fishing license number from Master-Data-Service", example = "LIC-KL-2026-8891")
    private String licenseNo;

    @Schema(description = "UUID of the master/captain user", example = "2a4e8c10-6b2d-4f9e-8c11-9b8a7c6d5e4f")
    private UUID masterUserId;
    @Schema(description = "Captain/skipper name recorded on the trip", example = "Ramesh Nair")
    private String captainName;

    @Schema(description = "Actual departure timestamp", example = "2026-10-15T05:00:00Z")
    private OffsetDateTime departureAt;
    @Schema(description = "Actual arrival timestamp at port", example = "2026-10-16T14:30:00Z")
    private OffsetDateTime arrivalAt;
    @Schema(description = "Expected return timestamp declared at departure", example = "2026-10-17T18:00:00Z")
    private OffsetDateTime expectedReturnAt;

    @Schema(description = "Formatted arrival time (HH:mm) in the configured business timezone (uses expectedReturnAt when SCHEDULED)", example = "14:30")
    private String arrivalTime;
    @Schema(description = "Arrival schedule status calculated from trip status, arrivalAt, and expectedReturnAt", example = "ON_TIME")
    private ArrivalScheduleStatus arrivalStatus;
}
