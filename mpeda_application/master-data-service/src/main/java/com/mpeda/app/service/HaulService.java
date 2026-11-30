package com.mpeda.app.service;

import com.mpeda.app.dto.request.HaulRequest;
import com.mpeda.app.dto.response.HaulResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.entity.enums.HaulStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface HaulService {
    PagedResponse<HaulResponse> listHauls(String search, UUID tripId, UUID gearId, String areaCode, HaulStatus status, Pageable pageable);
    HaulResponse createHaul(HaulRequest request);
    HaulResponse updateHaul(UUID id, HaulRequest request);
    HaulResponse getHaulById(UUID id);
}
