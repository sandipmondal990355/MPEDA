package com.mpeda.app.controller;

import com.mpeda.app.dto.request.SpeciesRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.SpeciesResponse;
import com.mpeda.app.service.SpeciesService;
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
@RequestMapping("/api/v1/species")
@RequiredArgsConstructor
@Tag(name = "Species Management", description = "Endpoints for managing FAO fish species master data")
public class SpeciesController {

    private final SpeciesService speciesService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Search species [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve paginated list of species filtered by search term and active status."
    )
    public ResponseEntity<ApiResponse<PagedResponse<SpeciesResponse>>> searchSpecies(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "commonName") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {
        
        log.info("REST GET /api/v1/species - search='{}', status={}, page={}, size={}", search, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        
        PagedResponse<SpeciesResponse> response = speciesService.searchSpecies(search, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Species retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Create species [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Create a new species entry with unique FAO 3-alpha code."
    )
    public ResponseEntity<ApiResponse<SpeciesResponse>> createSpecies(@Valid @RequestBody SpeciesRequest request) {
        log.info("REST POST /api/v1/species - FAO Code: {}", request.getFaocode());
        SpeciesResponse response = speciesService.createSpecies(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Species created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Update species [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Update an existing species entry by unique ID."
    )
    public ResponseEntity<ApiResponse<SpeciesResponse>> updateSpecies(
            @PathVariable UUID id,
            @Valid @RequestBody SpeciesRequest request) {
        
        log.info("REST PUT /api/v1/species/{} - FAO Code: {}", id, request.getFaocode());
        SpeciesResponse response = speciesService.updateSpecies(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Species updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get species by ID [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve single species details by UUID."
    )
    public ResponseEntity<ApiResponse<SpeciesResponse>> getSpeciesById(@PathVariable UUID id) {
        log.info("REST GET /api/v1/species/{}", id);
        SpeciesResponse response = speciesService.getSpeciesById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Species details fetched successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Delete species [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Delete a species entry by ID."
    )
    public ResponseEntity<ApiResponse<Void>> deleteSpecies(@PathVariable UUID id) {
        log.info("REST DELETE /api/v1/species/{}", id);
        speciesService.deleteSpecies(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Species deleted successfully"));
    }
}
