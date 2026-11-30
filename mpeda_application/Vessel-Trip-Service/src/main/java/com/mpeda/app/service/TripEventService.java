package com.mpeda.app.service;

import com.mpeda.app.dto.OfflineSyncRequest;
import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.SyncResponse;
import com.mpeda.app.dto.TripEventResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface TripEventService {

    SyncResponse synchronize(OfflineSyncRequest request);

    PageResponse<TripEventResponse> getTripEvents(UUID tripId, Pageable pageable);
}