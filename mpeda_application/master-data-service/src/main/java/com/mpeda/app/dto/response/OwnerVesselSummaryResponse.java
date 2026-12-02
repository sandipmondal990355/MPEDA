package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.VesselStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Lightweight vessel summary for the owner-vessels endpoint: no per-trip details,
 * only the total trip count.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Lightweight vessel summary with total trip count for owner vessels listing")
public class OwnerVesselSummaryResponse {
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

    @Schema(description = "Total number of trips recorded for this vessel", example = "14")
    private long totalTrips;
}
