package com.mpeda.app.controller;

import com.mpeda.app.dto.request.ReferenceValueRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.ReferenceValueResponse;
import com.mpeda.app.service.ReferenceValueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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
                      "Retrieve reference lookup key-value pairs filtered by reference type/category (e.g., PACKAGING_TYPE, PRESERVATION_METHOD, ICE_TYPE, GRADE) and active status."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Reference values retrieved successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<List<ReferenceValueResponse>>> getReferenceValues(
            @Parameter(description = "Optional reference type/category filter (e.g., PACKAGING_TYPE, PRESERVATION_METHOD, ICE_TYPE, GRADE)", example = "PACKAGING_TYPE")
            @RequestParam(required = false) String type,
            @Parameter(description = "Optional active flag filter (true = active only, omit or false = all matching)", example = "true")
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
                      "Create a new reference lookup key-value pair. `type`, `code`, `label`, `sortOrder`, and `active` are required."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Reference lookup entry creation payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = ReferenceValueRequest.class),
            examples = {
                @ExampleObject(
                    name = "Packaging Type Lookup",
                    summary = "Create PACKAGING_TYPE reference entry",
                    value = """
                    {
                      "type": "PACKAGING_TYPE",
                      "code": "BLOCK_FROZEN",
                      "label": "Block Frozen Carton (2kg / 10kg)",
                      "sortOrder": 1,
                      "active": true
                    }
                    """
                ),
                @ExampleObject(
                    name = "Preservation Method Lookup",
                    summary = "Create PRESERVATION_METHOD reference entry",
                    value = """
                    {
                      "type": "PRESERVATION_METHOD",
                      "code": "IQF",
                      "label": "Individually Quick Frozen",
                      "sortOrder": 2,
                      "active": true
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Reference value created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Duplicate type and code combination")
    })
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
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Updated reference lookup entry payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = ReferenceValueRequest.class),
            examples = {
                @ExampleObject(
                    name = "Update Reference Value",
                    summary = "Update label, sortOrder, or active flag",
                    value = """
                    {
                      "type": "PACKAGING_TYPE",
                      "code": "BLOCK_FROZEN",
                      "label": "Block Frozen Master Carton (10kg)",
                      "sortOrder": 1,
                      "active": true
                    }
                    """
                ),
                @ExampleObject(
                    name = "Deactivate Reference Value",
                    summary = "Mark lookup entry inactive",
                    value = """
                    {
                      "type": "PACKAGING_TYPE",
                      "code": "BLOCK_FROZEN",
                      "label": "Block Frozen Carton (2kg / 10kg)",
                      "sortOrder": 1,
                      "active": false
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Reference value updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Reference value not found with given UUID"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Duplicate type and code combination")
    })
    public ResponseEntity<ApiResponse<ReferenceValueResponse>> updateReferenceValue(
            @Parameter(description = "UUID of the reference value to update", required = true, example = "2da85f64-5717-4562-b3fc-2c963f66afa3")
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
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Reference value details fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Reference value not found with given UUID")
    })
    public ResponseEntity<ApiResponse<ReferenceValueResponse>> getReferenceValueById(
            @Parameter(description = "UUID of the reference value", required = true, example = "2da85f64-5717-4562-b3fc-2c963f66afa3")
            @PathVariable UUID id) {
        log.info("REST GET /api/v1/reference-values/{}", id);
        ReferenceValueResponse response = referenceValueService.getReferenceValueById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Reference value details fetched successfully"));
    }
}
