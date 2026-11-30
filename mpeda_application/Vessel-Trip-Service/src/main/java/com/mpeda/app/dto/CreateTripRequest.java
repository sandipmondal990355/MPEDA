package com.mpeda.app.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
public class CreateTripRequest {

    public CreateTripRequest() {
    }

    @NotNull
    private UUID vesselId;

    @NotNull
    private UUID masterUserId;

    private UUID departurePortId;

    @NotNull
    private OffsetDateTime plannedDepartureAt;
}
