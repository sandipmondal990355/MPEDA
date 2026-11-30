package com.mpeda.app.sevice;

import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.TraceabilityResponse;
import com.mpeda.app.dto.lot.CreateLotRequest;
import com.mpeda.app.dto.lot.LotResponse;
import com.mpeda.app.dto.lot.UpdateLotRequest;
import com.mpeda.app.enums.LotStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface LotService {

    LotResponse createLot(CreateLotRequest request);
    LotResponse getLot(UUID lotId);
    PageResponse<LotResponse> searchLots(UUID landingId, LotStatus status, Pageable pageable);
    LotResponse updateLot(UUID lotId, UpdateLotRequest request);
    void deleteLot(UUID lotId);
    TraceabilityResponse getTraceability(UUID lotId);

}
