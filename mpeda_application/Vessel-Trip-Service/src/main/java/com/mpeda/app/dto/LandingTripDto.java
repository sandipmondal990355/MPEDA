package com.mpeda.app.dto;

import com.mpeda.app.enums.TripStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

/** One landed trip: trip + vessel (Master-Data) + master/captain name (Identity). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LandingTripDto {
    private UUID tripId;
    private String tripNo;
    private TripStatus status;

    private UUID vesselId;
    private String vesselName;
    private String registrationNo;
    private String callSign;
    private String licenseNo;

    private UUID masterUserId;
    private String captainName;

    private OffsetDateTime departureAt;
    private OffsetDateTime arrivalAt;
    private OffsetDateTime expectedReturnAt;
}
