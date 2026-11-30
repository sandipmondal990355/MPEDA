package com.mpeda.app.sevice;

import com.mpeda.app.dto.CatchQuantityRequest;
import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.landing.CreateLandingRequest;
import com.mpeda.app.dto.landing.LandingItemResponse;
import com.mpeda.app.dto.landing.LandingResponse;
import com.mpeda.app.dto.landing.UpdateLandingRequest;
import com.mpeda.app.enums.LandingStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface LandingService {

    LandingResponse createLanding(CreateLandingRequest request);
    LandingResponse getLanding(UUID landingId);
    PageResponse<LandingResponse> searchLandings(UUID tripId, UUID landingCentreId,
                                                 LandingStatus status, Pageable pageable);
    LandingResponse updateLanding(UUID landingId, UpdateLandingRequest request);
    void deleteLanding(UUID landingId);
    LandingItemResponse addItem(UUID landingId, CatchQuantityRequest request);
    void deleteItem(UUID landingId, UUID itemId);

}
