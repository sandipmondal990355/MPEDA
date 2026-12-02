package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Representation of a Trip received from Vessel-Trip-Service.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Trip representation received from Vessel-Trip-Service")
public class ExternalTripDto {

    @Schema(description = "Unique identifier of the trip", example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
    private UUID id;

    @Schema(description = "Trip reference number", example = "TRIP-2026-0084")
    private String tripNo;

    @Schema(description = "Associated vessel UUID", example = "8fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID vesselId;

    @Schema(description = "Trip lifecycle status", example = "ARRIVED")
    private String status;

    @Schema(description = "FAO fishing area code", example = "FAO-51")
    private String fishingAreaCode;

    @Schema(description = "Trip departure timestamp", example = "2026-11-01T05:00:00+05:30")
    private OffsetDateTime departureAt;

    @Schema(description = "Trip arrival timestamp", example = "2026-11-05T18:30:00+05:30")
    private OffsetDateTime arrivalAt;

    @Schema(description = "Trip expected return timestamp", example = "2026-11-06T12:00:00+05:30")
    private OffsetDateTime expectedReturnAt;
}

