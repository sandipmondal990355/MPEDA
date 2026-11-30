package com.mpeda.app.controller;

import com.mpeda.app.dto.request.ProcessingPlantRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.ProcessingPlantResponse;
import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.service.ProcessingPlantService;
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
@RequestMapping("/api/v1/plants")
@RequiredArgsConstructor
@Tag(name = "Processing Plant Management", description = "Endpoints for managing seafood processing plant master data")
public class ProcessingPlantController {

    private final ProcessingPlantService plantService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "List processing plants [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve paginated list of processing plants filtered by search term and status."
    )
    public ResponseEntity<ApiResponse<PagedResponse<ProcessingPlantResponse>>> listPlants(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) GeneralStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.info("REST GET /api/v1/plants - search='{}', status={}, page={}, size={}", search, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PagedResponse<ProcessingPlantResponse> response = plantService.listPlants(search, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Processing plants retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_PLANT_WRITE)
    @Operation(
        summary = "Create processing plant [🔒 PLANT_WRITE]",
        description = SecurityRoles.SWAGGER_PLANT_WRITE +
                      "Create a new seafood processing plant entry."
    )
    public ResponseEntity<ApiResponse<ProcessingPlantResponse>> createPlant(@Valid @RequestBody ProcessingPlantRequest request) {
        log.info("REST POST /api/v1/plants - Code: {}", request.getCode());
        ProcessingPlantResponse response = plantService.createPlant(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Processing plant created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_PLANT_WRITE)
    @Operation(
        summary = "Update processing plant [🔒 PLANT_WRITE]",
        description = SecurityRoles.SWAGGER_PLANT_WRITE +
                      "Update an existing processing plant entry by ID."
    )
    public ResponseEntity<ApiResponse<ProcessingPlantResponse>> updatePlant(
            @PathVariable UUID id,
            @Valid @RequestBody ProcessingPlantRequest request) {

        log.info("REST PUT /api/v1/plants/{} - Code: {}", id, request.getCode());
        ProcessingPlantResponse response = plantService.updatePlant(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Processing plant updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get processing plant by ID [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve single processing plant details by UUID."
    )
    public ResponseEntity<ApiResponse<ProcessingPlantResponse>> getPlantById(@PathVariable UUID id) {
        log.info("REST GET /api/v1/plants/{}", id);
        ProcessingPlantResponse response = plantService.getPlantById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Processing plant details fetched successfully"));
    }
}
