package com.mpeda.app.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
public class UpdateTripRequest {

    public UpdateTripRequest() {
    }

    private OffsetDateTime plannedArrivalAt;

    @Size(max = 50)
    private String fishingArea;

    @Size(max = 2000)
    private String notes;
}