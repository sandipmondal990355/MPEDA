package com.mpeda.app.service;

import com.mpeda.app.dto.request.PresentationRequest;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.PresentationResponse;
import com.mpeda.app.entity.enums.GeneralStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PresentationService {
    PagedResponse<PresentationResponse> listPresentations(String name, GeneralStatus status, Pageable pageable);
    PresentationResponse createPresentation(PresentationRequest request);
    PresentationResponse updatePresentation(UUID id, PresentationRequest request);
    PresentationResponse getPresentationById(UUID id);
}