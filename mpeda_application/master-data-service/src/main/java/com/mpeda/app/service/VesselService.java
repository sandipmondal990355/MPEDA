package com.mpeda.app.service;

import com.mpeda.app.dto.request.VesselRequest;
import com.mpeda.app.dto.request.VesselUpdateRequest;
import com.mpeda.app.dto.response.*;
import com.mpeda.app.entity.enums.VesselStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface VesselService {
    PagedResponse<VesselResponse> searchVessels(String registrationNo, String name, UUID ownerId, VesselStatus status, Pageable pageable);
    VesselResponse createVessel(VesselRequest request);
    VesselResponse updateVessel(UUID id, VesselUpdateRequest request);
    VesselResponse getVesselById(UUID id);

    /**
     * Retrieves aggregated trip and catch count summary for a vessel following the flow:
     * vesselId -> tripId(s) -> catch record count.
     *
     * @param vesselId Vessel UUID
     * @param tripId Optional trip UUID filter
     * @return VesselTripCatchSummaryResponse
     */
    VesselTripCatchSummaryResponse getVesselTripCatchSummary(UUID vesselId, UUID tripId);

    /**
     * Retrieves catch record count and details for a specific trip belonging to a vessel.
     *
     * @param vesselId Vessel UUID
     * @param tripId Trip UUID
     * @return VesselTripSummaryDto
     */
    VesselTripSummaryDto getTripCatchSummary(UUID vesselId, UUID tripId);

    OwnerVesselsResponse getVesselsWithoutActiveTripByOwner(UUID ownerId, Pageable pageable);


}
