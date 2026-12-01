package com.mpeda.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** Counts shown on the "Operational summary" cards. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TodayCountResponse {

    /** The calendar day these counts are for. */
    private LocalDate date;

    private long todaysLandings;
    private long pendingWeighing;
    private long completed;
    private long pendingPurchase;
}
