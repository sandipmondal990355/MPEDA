package com.mpeda.app.sevice;

import com.mpeda.app.dto.*;
import com.mpeda.app.enums.CatchStatus;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface CatchService {

    List<CatchResponse> createCatch(CreateCatchRequest request);

    List<CatchResponse> updateCatches(List<UpdateCatchRequest> requests);

    List<CatchResponse> submitCatches(List<UUID> catchIds);

    CatchResponse getCatch(UUID catchId);

    PageResponse<CatchResponse> searchCatches(UUID tripId, UUID haulId, CatchStatus status, Pageable pageable);

    TripCatchesResponse getCatchesByTrip(UUID tripId, UUID haulId, CatchStatus status);

    SyncResponse synchronize(OfflineSyncRequest request);
}