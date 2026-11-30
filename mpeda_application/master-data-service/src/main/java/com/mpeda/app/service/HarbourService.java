package com.mpeda.app.service;

import com.mpeda.app.dto.request.HarbourRequest;
import com.mpeda.app.dto.response.HarbourResponse;
import com.mpeda.app.dto.response.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface HarbourService {
    PagedResponse<HarbourResponse> listHarbours(String search, String state, Boolean active, Pageable pageable);
    HarbourResponse createHarbour(HarbourRequest request);
    HarbourResponse updateHarbour(UUID id, HarbourRequest request);
    HarbourResponse getHarbourById(UUID id);
}
