package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.VesselStatus;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Aggregated trip, catch record count, and certificate summary for a fishing vessel")
public class VesselTripCatchSummaryResponse {

    @Schema(description = "Unique identifier of the vessel", example = "8fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID vesselId;

    @Schema(description = "Official maritime registration number", example = "IND-KL-02-MM-1042")
    private String registrationNo;

    @Schema(description = "Registered name of the fishing vessel", example = "Ocean Sagar Pride")
    private String name;

    @Schema(description = "IMO unique identifier", example = "IMO9876543")
    private String imoNo;

    @Schema(description = "Flag state of the registered vessel", example = "INDIA")
    private String flagCountry;

    @Schema(description = "Valid fishing license / permit number", example = "FISH/EXP/LIC/2026/089")
    private String licenseNo;

    @Schema(description = "Size of the vessel", example = "12 m")
    private String size;

    @Schema(description = "Operational status of the vessel (ACTIVE, INACTIVE, SUSPENDED, REJECT)", example = "ACTIVE")
    private VesselStatus status;

    /** Total number of trips for this vessel. */
    @Schema(description = "Total number of trips recorded for this vessel", example = "12")
    private long totalTrips;

    /** Total number of catch records across all trips for this vessel (in count, not in kg). */
    @Schema(description = "Total number of catch records across the returned trips (count, not weight in kg)", example = "48")
    private long totalCatchRecords;

    /** Total certificates / documents count for this vessel (if available). */
    @Schema(description = "Total certificates/documents count for this vessel from Document-Service (null if unavailable)", example = "3")
    private Long totalCertificates;

    /** List of trips belonging to this vessel along with their respective catch counts. */
    @Schema(description = "List of trips belonging to this vessel along with per-trip catch record counts")
    @Builder.Default
    private List<VesselTripSummaryDto> trips = new ArrayList<>();
}

