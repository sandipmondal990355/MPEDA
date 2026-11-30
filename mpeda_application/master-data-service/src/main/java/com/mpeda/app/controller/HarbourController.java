package com.mpeda.app.controller;

import com.mpeda.app.dto.request.HarbourRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.HarbourResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.service.HarbourService;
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
@RequestMapping("/api/v1/harbours")
@RequiredArgsConstructor
@Tag(name = "Harbour Management", description = "Endpoints for managing fishing harbour master data")
public class HarbourController {

    private final HarbourService harbourService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "List harbours [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve paginated list of harbours filtered by search, state, and active status."
    )
    public ResponseEntity<ApiResponse<PagedResponse<HarbourResponse>>> listHarbours(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) Boolean status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.info("REST GET /api/v1/harbours - search='{}', state='{}', status={}, page={}, size={}", search, state, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PagedResponse<HarbourResponse> response = harbourService.listHarbours(search, state, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Harbours retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Create harbour [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Create a new fishing harbour entry with geographic coordinates."
    )
    public ResponseEntity<ApiResponse<HarbourResponse>> createHarbour(@Valid @RequestBody HarbourRequest request) {
        log.info("REST POST /api/v1/harbours - Code: {}", request.getCode());
        HarbourResponse response = harbourService.createHarbour(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Harbour created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Update harbour [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Update an existing harbour entry by ID."
    )
    public ResponseEntity<ApiResponse<HarbourResponse>> updateHarbour(
            @PathVariable UUID id,
            @Valid @RequestBody HarbourRequest request) {

        log.info("REST PUT /api/v1/harbours/{} - Code: {}", id, request.getCode());
        HarbourResponse response = harbourService.updateHarbour(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Harbour updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get harbour by ID [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve single harbour details by UUID."
    )
    public ResponseEntity<ApiResponse<HarbourResponse>> getHarbourById(@PathVariable UUID id) {
        log.info("REST GET /api/v1/harbours/{}", id);
        HarbourResponse response = harbourService.getHarbourById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Harbour details fetched successfully"));
    }
}
