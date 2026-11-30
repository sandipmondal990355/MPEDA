package com.mpeda.app.service;

import com.mpeda.app.dto.request.VehicleRequest;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.VehicleResponse;
import com.mpeda.app.entity.enums.GeneralStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface VehicleService {
    PagedResponse<VehicleResponse> listVehicles(String registrationNo, String vehicleType, GeneralStatus status, Pageable pageable);
    VehicleResponse createVehicle(VehicleRequest request);
    VehicleResponse updateVehicle(UUID id, VehicleRequest request);
    VehicleResponse getVehicleById(UUID id);
}
