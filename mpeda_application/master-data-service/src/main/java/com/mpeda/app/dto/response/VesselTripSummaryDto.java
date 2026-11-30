package com.mpeda.app.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Summary DTO for a trip and its total catch record count.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VesselTripSummaryDto {

    private UUID tripId;
    private String tripNo;
    private String status;
    private String fishingAreaCode;
    private OffsetDateTime departureAt;
    private OffsetDateTime arrivalAt;
    private OffsetDateTime expectedReturnAt;

    /** Total number of catch records for this respective trip ID. */
    private long catchRecordCount;
}

