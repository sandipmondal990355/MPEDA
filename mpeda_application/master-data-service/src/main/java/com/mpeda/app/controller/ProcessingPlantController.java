package com.mpeda.app.controller;

import com.mpeda.app.dto.request.ProcessingPlantRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.ProcessingPlantResponse;
import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.service.ProcessingPlantService;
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
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Processing plants retrieved successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid query parameter or sort field"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<PagedResponse<ProcessingPlantResponse>>> listPlants(
            @Parameter(description = "Optional search keyword matching plant code, name, or license number", example = "Cochin")
            @RequestParam(required = false) String search,
            @Parameter(description = "Optional lifecycle status filter (ACTIVE, INACTIVE)", example = "ACTIVE")
            @RequestParam(required = false) GeneralStatus status,
            @Parameter(description = "Zero-based page index (default: 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (default: 20)", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Entity field name to sort by (default: name)", example = "name")
            @RequestParam(defaultValue = "name") String sortBy,
            @Parameter(description = "Sort direction: ASC or DESC (default: ASC)", example = "ASC", schema = @Schema(allowableValues = {"ASC", "DESC"}, defaultValue = "ASC"))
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
                      "Create a new seafood processing plant entry. `code`, `name`, and `status` are required."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Processing plant creation payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = ProcessingPlantRequest.class),
            examples = {
                @ExampleObject(
                    name = "Create Active Processing Plant",
                    summary = "Full processing plant payload",
                    value = """
                    {
                      "code": "PLANT-KL-009",
                      "name": "Cochin Cold Storage & Processing Works",
                      "licenseNo": "MPEDA/PLANT/2026/045",
                      "address": "Industrial Estate, Aroor, Alappuzha, Kerala - 688534",
                      "status": "ACTIVE"
                    }
                    """
                ),
                @ExampleObject(
                    name = "Create Minimal Processing Plant",
                    summary = "Required fields only",
                    value = """
                    {
                      "code": "PLANT-KL-010",
                      "name": "Kollam Marine Processing Unit",
                      "status": "ACTIVE"
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Processing plant created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, MPEDA_OFFICER, OPERATOR, or PROCESSING_UNIT role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Processing plant with the same code already exists")
    })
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
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Updated processing plant payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = ProcessingPlantRequest.class),
            examples = {
                @ExampleObject(
                    name = "Update Processing Plant",
                    summary = "Update license and address keeping ACTIVE status",
                    value = """
                    {
                      "code": "PLANT-KL-009",
                      "name": "Cochin Cold Storage & Processing Works Pvt Ltd",
                      "licenseNo": "MPEDA/PLANT/2026/045-R1",
                      "address": "Plot 4, Industrial Estate, Aroor, Alappuzha, Kerala - 688534",
                      "status": "ACTIVE"
                    }
                    """
                ),
                @ExampleObject(
                    name = "Deactivate Processing Plant",
                    summary = "Set plant status to INACTIVE",
                    value = """
                    {
                      "code": "PLANT-KL-009",
                      "name": "Cochin Cold Storage & Processing Works",
                      "licenseNo": "MPEDA/PLANT/2026/045",
                      "address": "Industrial Estate, Aroor, Alappuzha, Kerala - 688534",
                      "status": "INACTIVE"
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Processing plant updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, MPEDA_OFFICER, OPERATOR, or PROCESSING_UNIT role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Processing plant not found with given UUID"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Another processing plant with the same code already exists")
    })
    public ResponseEntity<ApiResponse<ProcessingPlantResponse>> updatePlant(
            @Parameter(description = "UUID of the processing plant to update", required = true, example = "1ca85f64-5717-4562-b3fc-2c963f66afa2")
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
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Processing plant details fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Processing plant not found with given UUID")
    })
    public ResponseEntity<ApiResponse<ProcessingPlantResponse>> getPlantById(
            @Parameter(description = "UUID of the processing plant", required = true, example = "1ca85f64-5717-4562-b3fc-2c963f66afa2")
            @PathVariable UUID id) {
        log.info("REST GET /api/v1/plants/{}", id);
        ProcessingPlantResponse response = plantService.getPlantById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Processing plant details fetched successfully"));
    }
}
