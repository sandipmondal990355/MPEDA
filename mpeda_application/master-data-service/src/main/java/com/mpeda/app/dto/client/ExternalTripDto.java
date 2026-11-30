package com.mpeda.app.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
public class ExternalTripDto {

    private UUID id;
    private String tripNo;
    private UUID vesselId;
    private String status;
    private String fishingAreaCode;
    private OffsetDateTime departureAt;
    private OffsetDateTime arrivalAt;
    private OffsetDateTime expectedReturnAt;
}

