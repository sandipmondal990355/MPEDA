package com.mpeda.app.controller;

import com.mpeda.app.dto.request.FishingGearRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.FishingGearResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.service.FishingGearService;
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
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Fishing gears retrieved successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid query parameter or sort field"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<PagedResponse<FishingGearResponse>>> listGears(
            @Parameter(description = "Optional active flag filter (true = active only, false = inactive only)", example = "true")
            @RequestParam(required = false) Boolean status,
            @Parameter(description = "Zero-based page index (default: 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (default: 20)", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Entity field name to sort by (default: name)", example = "name")
            @RequestParam(defaultValue = "name") String sortBy,
            @Parameter(description = "Sort direction: ASC or DESC (default: ASC)", example = "ASC", schema = @Schema(allowableValues = {"ASC", "DESC"}, defaultValue = "ASC"))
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
                      "Create a new fishing gear master data entry. `code`, `name`, and `active` are required."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Fishing gear creation payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = FishingGearRequest.class),
            examples = {
                @ExampleObject(
                    name = "Create Otter Trawl Gear",
                    summary = "Active commercial fishing gear",
                    value = """
                    {
                      "code": "GEAR-OT-01",
                      "name": "Otter Trawl",
                      "description": "Bottom trawling net fitted with otter boards used for offshore shrimp and demersal fish catch",
                      "active": true
                    }
                    """
                ),
                @ExampleObject(
                    name = "Create Gillnet Gear",
                    summary = "Minimal active gear payload",
                    value = """
                    {
                      "code": "GEAR-GN-02",
                      "name": "Drift Gillnet",
                      "active": true
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Fishing gear created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Fishing gear with the same code already exists")
    })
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
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Updated fishing gear payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = FishingGearRequest.class),
            examples = {
                @ExampleObject(
                    name = "Update Fishing Gear",
                    summary = "Update description and keep active",
                    value = """
                    {
                      "code": "GEAR-OT-01",
                      "name": "Otter Trawl (Modified)",
                      "description": "Updated square-mesh codend bottom trawling net",
                      "active": true
                    }
                    """
                ),
                @ExampleObject(
                    name = "Deactivate Fishing Gear",
                    summary = "Mark fishing gear inactive",
                    value = """
                    {
                      "code": "GEAR-OT-01",
                      "name": "Otter Trawl",
                      "description": "Deprecated gear type",
                      "active": false
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Fishing gear updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Fishing gear not found with given UUID"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Another fishing gear with the same code already exists")
    })
    public ResponseEntity<ApiResponse<FishingGearResponse>> updateGear(
            @Parameter(description = "UUID of the fishing gear to update", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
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
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Fishing gear details fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Fishing gear not found with given UUID")
    })
    public ResponseEntity<ApiResponse<FishingGearResponse>> getGearById(
            @Parameter(description = "UUID of the fishing gear", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
            @PathVariable UUID id) {
        log.info("REST GET /api/v1/gears/{}", id);
        FishingGearResponse response = gearService.getGearById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Fishing gear details fetched successfully"));
    }
}
