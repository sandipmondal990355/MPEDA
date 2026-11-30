package com.mpeda.app.controller;

import com.mpeda.app.dto.request.HaulRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.HaulResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.entity.enums.HaulStatus;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.HaulService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/hauls")
@RequiredArgsConstructor
@Tag(name = "Haul Management", description = "Endpoints for managing haul master data")
public class HaulController {

    private final HaulService haulService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "List hauls [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve paginated list of hauls, optionally filtered by haul number/name search, trip, gear, area code and status."
    )
    public ResponseEntity<ApiResponse<PagedResponse<HaulResponse>>> listHauls(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID tripId,
            @RequestParam(required = false) UUID gearId,
            @RequestParam(required = false) String areaCode,
            @RequestParam(required = false) HaulStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "startedAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir) {

        log.info("REST GET /api/v1/hauls - search={}, tripId={}, gearId={}, areaCode={}, status={}, page={}, size={}",
                search, tripId, gearId, areaCode, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PagedResponse<HaulResponse> response = haulService.listHauls(search, tripId, gearId, areaCode, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Hauls retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_VESSEL_WRITE)
    @Operation(
        summary = "Create haul [🔒 VESSEL_WRITE]",
        description = SecurityRoles.SWAGGER_VESSEL_WRITE +
                      "Create a new haul master data entry. `name` and `haulNo` are mandatory; `status` defaults to `OPEN`."
    )
    public ResponseEntity<ApiResponse<HaulResponse>> createHaul(@Valid @RequestBody HaulRequest request) {
        log.info("REST POST /api/v1/hauls - HaulNo: {}", request.getHaulNo());
        HaulResponse response = haulService.createHaul(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Haul created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_VESSEL_WRITE)
    @Operation(
        summary = "Update haul [🔒 VESSEL_WRITE]",
        description = SecurityRoles.SWAGGER_VESSEL_WRITE +
                      "Update an existing haul by ID."
    )
    public ResponseEntity<ApiResponse<HaulResponse>> updateHaul(
            @PathVariable UUID id,
            @Valid @RequestBody HaulRequest request) {

        log.info("REST PUT /api/v1/hauls/{} - HaulNo: {}", id, request.getHaulNo());
        HaulResponse response = haulService.updateHaul(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Haul updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get haul by ID [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve single haul details by UUID."
    )
    public ResponseEntity<ApiResponse<HaulResponse>> getHaulById(@PathVariable UUID id) {
        log.info("REST GET /api/v1/hauls/{}", id);
        HaulResponse response = haulService.getHaulById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Haul details fetched successfully"));
    }
}
