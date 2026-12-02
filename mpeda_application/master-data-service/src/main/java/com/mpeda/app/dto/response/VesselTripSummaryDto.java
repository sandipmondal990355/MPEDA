package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Summary of a vessel trip and its total catch record count")
public class VesselTripSummaryDto {

    @Schema(description = "Unique identifier of the trip", example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
    private UUID tripId;

    @Schema(description = "Trip reference number", example = "TRIP-2026-0084")
    private String tripNo;

    @Schema(description = "Trip lifecycle status (e.g., ACTIVE, ARRIVED, COMPLETED)", example = "ARRIVED")
    private String status;

    @Schema(description = "FAO fishing area code for the trip", example = "FAO-51")
    private String fishingAreaCode;

    @Schema(description = "Trip departure timestamp in ISO-8601 format", example = "2026-11-01T05:00:00+05:30")
    private OffsetDateTime departureAt;

    @Schema(description = "Trip actual arrival timestamp in ISO-8601 format", example = "2026-11-05T18:30:00+05:30")
    private OffsetDateTime arrivalAt;

    @Schema(description = "Trip expected return timestamp in ISO-8601 format", example = "2026-11-06T12:00:00+05:30")
    private OffsetDateTime expectedReturnAt;

    /** Total number of catch records for this respective trip ID. */
    @Schema(description = "Total number of catch records logged for this trip (count)", example = "15")
    private long catchRecordCount;
}

