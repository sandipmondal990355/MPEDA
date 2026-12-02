package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Home-port landing summary for today's calendar day with paginated vessel landing records")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HomePortLandingResponse {
    @Schema(description = "UUID of the home port / harbour", example = "5d2e9a40-1c7b-4e8a-9f33-112233445566")
    private UUID homePortId;
    @Schema(description = "Name of the home port / harbour", example = "Cochin Fisheries Harbour")
    private String homePortName;
    @Schema(description = "Short code of the home port / harbour", example = "KL-COK")
    private String homePortCode;

    /** The calendar day that was counted, in {@link #timezone}. */
    @Schema(description = "Calendar date counted in the configured business timezone", example = "2026-10-16")
    private LocalDate date;
    @Schema(description = "IANA timezone used to determine 'today'", example = "Asia/Kolkata")
    private String timezone;

    /** Total trips that arrived on {@link #date} at this home port (not just this page). */
    @Schema(description = "Total number of trips that arrived today at this home port across all pages", example = "12")
    private long totalLandingsToday;

    @Schema(description = "Paginated list of today's landed trips enriched with Master-Data vessel details")
    private PageResponse<LandingTripDto> landings;
}
