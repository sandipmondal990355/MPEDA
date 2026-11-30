package com.mpeda.app.controller;

import com.mpeda.app.dto.request.ReferenceValueRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.ReferenceValueResponse;
import com.mpeda.app.service.ReferenceValueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.mpeda.app.security.SecurityRoles;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/reference-values")
@RequiredArgsConstructor
@Tag(name = "Reference Values Management", description = "Endpoints for retrieving reference data lookups")
public class ReferenceValueController {

    private final ReferenceValueService referenceValueService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get reference values [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve reference lookup key-value pairs by reference type and active status."
    )
    public ResponseEntity<ApiResponse<List<ReferenceValueResponse>>> getReferenceValues(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Boolean status) {

        log.info("REST GET /api/v1/reference-values - type='{}', status={}", type, status);
        List<ReferenceValueResponse> response = referenceValueService.getReferenceValues(type, status);
        return ResponseEntity.ok(ApiResponse.success(response, "Reference values retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Create reference value [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Create a new reference lookup key-value pair."
    )
    public ResponseEntity<ApiResponse<ReferenceValueResponse>> createReferenceValue(@Valid @RequestBody ReferenceValueRequest request) {
        log.info("REST POST /api/v1/reference-values - Type: {}, Code: {}", request.getType(), request.getCode());
        ReferenceValueResponse response = referenceValueService.createReferenceValue(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Reference value created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Update reference value [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Update an existing reference lookup entry by ID."
    )
    public ResponseEntity<ApiResponse<ReferenceValueResponse>> updateReferenceValue(
            @PathVariable UUID id,
            @Valid @RequestBody ReferenceValueRequest request) {

        log.info("REST PUT /api/v1/reference-values/{} - Type: {}, Code: {}", id, request.getType(), request.getCode());
        ReferenceValueResponse response = referenceValueService.updateReferenceValue(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Reference value updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get reference value by ID [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve single reference value details by UUID."
    )
    public ResponseEntity<ApiResponse<ReferenceValueResponse>> getReferenceValueById(@PathVariable UUID id) {
        log.info("REST GET /api/v1/reference-values/{}", id);
        ReferenceValueResponse response = referenceValueService.getReferenceValueById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Reference value details fetched successfully"));
    }
}
