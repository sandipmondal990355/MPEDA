package com.mpeda.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HomePortLandingResponse {
    private UUID homePortId;
    private String homePortName;
    private String homePortCode;

    /** The calendar day that was counted, in {@link #timezone}. */
    private LocalDate date;
    private String timezone;

    /** Total trips that arrived on {@link #date} at this home port (not just this page). */
    private long totalLandingsToday;

    private PageResponse<LandingTripDto> landings;
}
