package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.VesselStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Aggregated summary response for a vessel, its total trips, total catch records (count, not in kg),
 * and per-trip catch counts.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VesselTripCatchSummaryResponse {

    private UUID vesselId;
    private String registrationNo;
    private String name;
    private String imoNo;
    private String flagCountry;
    private String licenseNo;
    private String size;
    private VesselStatus status;

    /** Total number of trips for this vessel. */
    private long totalTrips;

    /** Total number of catch records across all trips for this vessel (in count, not in kg). */
    private long totalCatchRecords;

    /** Total certificates / documents count for this vessel (if available). */
    private Long totalCertificates;

    /** List of trips belonging to this vessel along with their respective catch counts. */
    @Builder.Default
    private List<VesselTripSummaryDto> trips = new ArrayList<>();
}

