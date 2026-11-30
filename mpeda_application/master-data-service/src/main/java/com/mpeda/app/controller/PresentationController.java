package com.mpeda.app.controller;

import com.mpeda.app.dto.request.PresentationRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.PresentationResponse;
import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.PresentationService;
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
@RequestMapping("/api/v1/presentations")
@RequiredArgsConstructor
@Tag(name = "Presentation Management", description = "Endpoints for managing fish presentation master data")
public class PresentationController {

    private final PresentationService presentationService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
            summary = "List presentations [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Retrieve a paginated list of presentations filtered by name and status."
    )
    public ResponseEntity<ApiResponse<PagedResponse<PresentationResponse>>> listPresentations(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) GeneralStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "presentationNo") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.info("REST GET /api/v1/presentations - name='{}', status={}, page={}, size={}", name, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PagedResponse<PresentationResponse> response = presentationService.listPresentations(name, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Presentations retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
            summary = "Create presentation [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                    "Create a new presentation. `presentationNo` (PRSN-01, PRSN-02, ...) is generated automatically."
    )
    public ResponseEntity<ApiResponse<PresentationResponse>> createPresentation(@Valid @RequestBody PresentationRequest request) {
        log.info("REST POST /api/v1/presentations - Name: {}", request.getPresentationName());
        PresentationResponse response = presentationService.createPresentation(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Presentation created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
            summary = "Update presentation [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                    "Update the name or status of a presentation. The presentation number never changes."
    )
    public ResponseEntity<ApiResponse<PresentationResponse>> updatePresentation(
            @PathVariable UUID id,
            @Valid @RequestBody PresentationRequest request) {

        log.info("REST PUT /api/v1/presentations/{} - Name: {}", id, request.getPresentationName());
        PresentationResponse response = presentationService.updatePresentation(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Presentation updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
            summary = "Get presentation by ID [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Retrieve a single presentation by UUID."
    )
    public ResponseEntity<ApiResponse<PresentationResponse>> getPresentationById(@PathVariable UUID id) {
        log.info("REST GET /api/v1/presentations/{}", id);
        PresentationResponse response = presentationService.getPresentationById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Presentation fetched successfully"));
    }
}