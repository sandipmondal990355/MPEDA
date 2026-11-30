package com.mpeda.app.service;

import com.mpeda.app.dto.*;
import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface HaulService {

    HaulResponse createHaul(UUID tripId, CreateHaulRequest request);

    GpsPointResponse captureGpsPoint(UUID haulId, GpsPointRequest request);

    PageResponse<HaulResponse> listHauls(UUID tripId, Pageable pageable);

    List<GpsPointResponse> getGpsTrail(UUID tripId, OffsetDateTime from, OffsetDateTime to);
}