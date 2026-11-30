package com.mpeda.app.controller;

import com.mpeda.app.dto.request.VehicleRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.VehicleResponse;
import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.service.VehicleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.mpeda.app.security.SecurityRoles;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/vehicles")
@RequiredArgsConstructor
@Tag(name = "Vehicle Management", description = "Endpoints for managing transport vehicle master data")
public class VehicleController {

    private final VehicleService vehicleService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "List vehicles [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve paginated list of vehicles filtered by registration number, vehicle type, and status."
    )
    public ResponseEntity<ApiResponse<PagedResponse<VehicleResponse>>> listVehicles(
            @RequestParam(required = false) String registrationNo,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) GeneralStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "registrationNo") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.info("REST GET /api/v1/vehicles - regNo='{}', type='{}', status={}, page={}, size={}", registrationNo, type, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PagedResponse<VehicleResponse> response = vehicleService.listVehicles(registrationNo, type, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Vehicles retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    @Operation(
        summary = "Create vehicle [🔒 VEHICLE_WRITE]",
        description = SecurityRoles.SWAGGER_VEHICLE_WRITE +
                      "Create a new seafood transport vehicle entry."
    )
    public ResponseEntity<ApiResponse<VehicleResponse>> createVehicle(@Valid @RequestBody VehicleRequest request) {
        log.info("REST POST /api/v1/vehicles - RegNo: {}", request.getRegistrationNo());
        VehicleResponse response = vehicleService.createVehicle(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Vehicle created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    @Operation(
        summary = "Update vehicle [🔒 VEHICLE_WRITE]",
        description = SecurityRoles.SWAGGER_VEHICLE_WRITE +
                      "Update an existing vehicle entry by ID."
    )
    public ResponseEntity<ApiResponse<VehicleResponse>> updateVehicle(
            @PathVariable UUID id,
            @Valid @RequestBody VehicleRequest request) {

        log.info("REST PUT /api/v1/vehicles/{} - RegNo: {}", id, request.getRegistrationNo());
        VehicleResponse response = vehicleService.updateVehicle(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Vehicle updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get vehicle by ID [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve single vehicle details by UUID."
    )
    public ResponseEntity<ApiResponse<VehicleResponse>> getVehicleById(@PathVariable UUID id) {
        log.info("REST GET /api/v1/vehicles/{}", id);
        VehicleResponse response = vehicleService.getVehicleById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Vehicle details fetched successfully"));
    }
}
