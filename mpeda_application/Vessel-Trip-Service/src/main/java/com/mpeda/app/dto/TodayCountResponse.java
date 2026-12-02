package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** Counts shown on the "Operational summary" cards. */
@Schema(description = "Operational summary card counts for today's vessel landings and downstream statuses")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TodayCountResponse {

    /** The calendar day these counts are for. */
    @Schema(description = "Calendar date in the configured business timezone (Asia/Kolkata)", example = "2026-10-16")
    private LocalDate date;

    @Schema(description = "Total landings recorded today", example = "24")
    private long todaysLandings;
    @Schema(description = "Landings awaiting catch weighing", example = "8")
    private long pendingWeighing;
    @Schema(description = "Landings with completed weighing/processing", example = "16")
    private long completed;
    @Schema(description = "Landings awaiting purchase/procurement", example = "5")
    private long pendingPurchase;
}
