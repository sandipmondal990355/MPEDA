package com.mpeda.app.service;

import com.mpeda.app.dto.request.FishingGearRequest;
import com.mpeda.app.dto.response.FishingGearResponse;
import com.mpeda.app.dto.response.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface FishingGearService {
    PagedResponse<FishingGearResponse> listGears(Boolean active, Pageable pageable);
    FishingGearResponse createGear(FishingGearRequest request);
    FishingGearResponse updateGear(UUID id, FishingGearRequest request);
    FishingGearResponse getGearById(UUID id);
}
