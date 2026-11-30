package com.mpeda.app.controller;

import com.mpeda.app.dto.request.LandingCentreRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.LandingCentreResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.service.LandingCentreService;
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
@RequestMapping("/api/v1/landing-centres")
@RequiredArgsConstructor
@Tag(name = "Landing Centre Management", description = "Endpoints for managing landing centre master data")
public class LandingCentreController {

    private final LandingCentreService landingCentreService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "List landing centres [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve paginated list of landing centres filtered by harbour ID, search, and active status."
    )
    public ResponseEntity<ApiResponse<PagedResponse<LandingCentreResponse>>> listLandingCentres(
            @RequestParam(required = false) UUID harbourId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.info("REST GET /api/v1/landing-centres - harbourId={}, search='{}', status={}, page={}, size={}", harbourId, search, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PagedResponse<LandingCentreResponse> response = landingCentreService.listLandingCentres(harbourId, search, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Landing centres retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Create landing centre [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Create a new landing centre entry linked to a harbour."
    )
    public ResponseEntity<ApiResponse<LandingCentreResponse>> createLandingCentre(@Valid @RequestBody LandingCentreRequest request) {
        log.info("REST POST /api/v1/landing-centres - Code: {}", request.getCode());
        LandingCentreResponse response = landingCentreService.createLandingCentre(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Landing centre created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Update landing centre [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Update an existing landing centre entry by ID."
    )
    public ResponseEntity<ApiResponse<LandingCentreResponse>> updateLandingCentre(
            @PathVariable UUID id,
            @Valid @RequestBody LandingCentreRequest request) {

        log.info("REST PUT /api/v1/landing-centres/{} - Code: {}", id, request.getCode());
        LandingCentreResponse response = landingCentreService.updateLandingCentre(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Landing centre updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get landing centre by ID [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve single landing centre details by UUID."
    )
    public ResponseEntity<ApiResponse<LandingCentreResponse>> getLandingCentreById(@PathVariable UUID id) {
        log.info("REST GET /api/v1/landing-centres/{}", id);
        LandingCentreResponse response = landingCentreService.getLandingCentreById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Landing centre details fetched successfully"));
    }
}
