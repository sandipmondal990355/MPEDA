package com.mpeda.app.sevice;

import com.mpeda.app.dto.procurement.CreateProcurementRequest;
import com.mpeda.app.dto.procurement.ProcurementResponse;
import com.mpeda.app.dto.procurement.VesselTripProcurementsResponse;
import com.mpeda.app.enums.ProcurementStatus;

import java.util.UUID;

public interface ProcurementService {

    ProcurementResponse createProcurement(CreateProcurementRequest request);

    VesselTripProcurementsResponse getProcurementsByVesselAndTrip(UUID vesselId,
                                                                  UUID tripId,
                                                                  ProcurementStatus status,
                                                                  UUID buyerId);

    ProcurementResponse getProcurementByTripVesselAndId(UUID tripId, UUID vesselId, UUID procurementId);

    int releaseExpiredLocks();
}
