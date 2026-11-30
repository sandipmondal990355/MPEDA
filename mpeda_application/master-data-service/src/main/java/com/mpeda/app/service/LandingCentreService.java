package com.mpeda.app.service;

import com.mpeda.app.dto.request.LandingCentreRequest;
import com.mpeda.app.dto.response.LandingCentreResponse;
import com.mpeda.app.dto.response.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface LandingCentreService {
    PagedResponse<LandingCentreResponse> listLandingCentres(UUID harbourId, String search, Boolean active, Pageable pageable);
    LandingCentreResponse createLandingCentre(LandingCentreRequest request);
    LandingCentreResponse updateLandingCentre(UUID id, LandingCentreRequest request);
    LandingCentreResponse getLandingCentreById(UUID id);
}
