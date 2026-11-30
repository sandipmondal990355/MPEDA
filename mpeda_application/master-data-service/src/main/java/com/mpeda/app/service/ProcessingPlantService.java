package com.mpeda.app.service;

import com.mpeda.app.dto.request.ProcessingPlantRequest;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.ProcessingPlantResponse;
import com.mpeda.app.entity.enums.GeneralStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ProcessingPlantService {
    PagedResponse<ProcessingPlantResponse> listPlants(String search, GeneralStatus status, Pageable pageable);
    ProcessingPlantResponse createPlant(ProcessingPlantRequest request);
    ProcessingPlantResponse updatePlant(UUID id, ProcessingPlantRequest request);
    ProcessingPlantResponse getPlantById(UUID id);
}
