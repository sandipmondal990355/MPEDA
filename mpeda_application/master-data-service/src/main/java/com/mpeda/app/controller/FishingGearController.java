package com.mpeda.app.controller;

import com.mpeda.app.dto.request.FishingGearRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.FishingGearResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.service.FishingGearService;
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
@RequestMapping("/api/v1/gears")
@RequiredArgsConstructor
@Tag(name = "Fishing Gear Management", description = "Endpoints for managing fishing gear master data")
public class FishingGearController {

    private final FishingGearService gearService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "List fishing gears [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve paginated list of fishing gears filtered by active status."
    )
    public ResponseEntity<ApiResponse<PagedResponse<FishingGearResponse>>> listGears(
            @RequestParam(required = false) Boolean status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.info("REST GET /api/v1/gears - status={}, page={}, size={}", status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PagedResponse<FishingGearResponse> response = gearService.listGears(status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Fishing gears retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Create fishing gear [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Create a new fishing gear master data entry."
    )
    public ResponseEntity<ApiResponse<FishingGearResponse>> createGear(@Valid @RequestBody FishingGearRequest request) {
        log.info("REST POST /api/v1/gears - Code: {}", request.getCode());
        FishingGearResponse response = gearService.createGear(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Fishing gear created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Update fishing gear [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Update an existing fishing gear entry by ID."
    )
    public ResponseEntity<ApiResponse<FishingGearResponse>> updateGear(
            @PathVariable UUID id,
            @Valid @RequestBody FishingGearRequest request) {

        log.info("REST PUT /api/v1/gears/{} - Code: {}", id, request.getCode());
        FishingGearResponse response = gearService.updateGear(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Fishing gear updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get fishing gear by ID [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve single fishing gear details by UUID."
    )
    public ResponseEntity<ApiResponse<FishingGearResponse>> getGearById(@PathVariable UUID id) {
        log.info("REST GET /api/v1/gears/{}", id);
        FishingGearResponse response = gearService.getGearById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Fishing gear details fetched successfully"));
    }
}
