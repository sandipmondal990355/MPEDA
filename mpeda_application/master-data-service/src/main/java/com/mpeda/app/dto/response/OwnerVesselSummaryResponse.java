package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.VesselStatus;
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
public class OwnerVesselSummaryResponse {
    private UUID vesselId;
    private String registrationNo;
    private String name;
    private String imoNo;
    private String flagCountry;
    private String licenseNo;
    private String size;
    private VesselStatus status;
    private long totalTrips;
}
