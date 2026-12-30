package com.mpeda.app.sevice;

import com.mpeda.app.dto.procurement.AgentDailyLotsResponse;
import com.mpeda.app.dto.procurement.CancelProcurementRequest;
import com.mpeda.app.dto.procurement.CancelProcurementResponse;
import com.mpeda.app.dto.procurement.CatchLotsSummaryResponse;
import com.mpeda.app.dto.procurement.CreateProcurementRequest;
import com.mpeda.app.dto.procurement.ExporterDailyLotsResponse;
import com.mpeda.app.dto.procurement.ExporterSegregatedLotsResponse;
import com.mpeda.app.dto.procurement.LotDetailsResponse;
import com.mpeda.app.dto.procurement.ProcurementCancellationResponse;
import com.mpeda.app.dto.procurement.ProcurementResponse;
import com.mpeda.app.dto.procurement.VesselTripProcurementsResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ProcurementService {

    ProcurementResponse createProcurement(CreateProcurementRequest request);

    List<ProcurementResponse> confirmProcurements(List<UUID> procurementIds);

    List<ProcurementResponse> sendForPendingApproval(List<UUID> procurementIds);

    default List<ProcurementResponse> getAllPendingApprovals(String status,
                                                             UUID sellerId,
                                                             UUID buyerId,
                                                             UUID vesselId,
                                                             UUID tripId) {
        return getAllPendingApprovals(status, sellerId, null, buyerId, vesselId, tripId);
    }

    List<ProcurementResponse> getAllPendingApprovals(String status,
                                                     UUID sellerId,
                                                     UUID captainId,
                                                     UUID buyerId,
                                                     UUID vesselId,
                                                     UUID tripId);

    VesselTripProcurementsResponse getProcurementsByVesselAndTrip(UUID vesselId,
                                                                  UUID tripId,
                                                                  String status,
                                                                  UUID buyerId);

    ProcurementResponse getProcurementByTripVesselAndId(UUID tripId, UUID vesselId, UUID procurementId);

    CancelProcurementResponse cancelProcurement(UUID procurementId, CancelProcurementRequest request);

    List<CancelProcurementResponse> cancelProcurements(List<UUID> procurementIds, String cancelledReason);

    List<ProcurementCancellationResponse> getCancellations(UUID procurementId);

    VesselTripProcurementsResponse generateLotsForVesselAndTrip(UUID vesselId, UUID tripId, UUID buyerId, UUID sellerId, List<UUID> speciesIds);

    CatchLotsSummaryResponse getLotsByVesselTripAndBuyer(UUID vesselId, UUID tripId, UUID buyerId);

    AgentDailyLotsResponse getTodayLotsByAgent(UUID agentId, LocalDate date);

    AgentDailyLotsResponse getTodayLotsByExporterAndAgent(UUID exporterId, UUID agentId, LocalDate date);

    ExporterDailyLotsResponse getTodayLotsByExporter(UUID exporterId, LocalDate date);

    ExporterSegregatedLotsResponse getSegregatedLotsByExporter(UUID exporterId, LocalDate date);

    LotDetailsResponse getByLotId(String lotId);

    int releaseExpiredLocks();
}
