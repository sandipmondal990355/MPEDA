package com.mpeda.app.controller;

import com.mpeda.app.dto.request.HarbourRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.HarbourResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.service.HarbourService;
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
@RequestMapping("/api/v1/harbours")
@RequiredArgsConstructor
@Tag(name = "Harbour Management", description = "Endpoints for managing fishing harbour master data")
public class HarbourController {

    private final HarbourService harbourService;

    @GetMapping
    @Operation(
        summary = "List harbours [Public]",
        description = "**Access:** Public (no authentication required)\n\n" +
                      "Retrieve paginated list of harbours filtered by search, state, and active status."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Harbours retrieved successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid query parameter or sort field")
    })
    public ResponseEntity<ApiResponse<PagedResponse<HarbourResponse>>> listHarbours(
            @Parameter(description = "Optional search keyword matching harbour code or name", example = "Cochin")
            @RequestParam(required = false) String search,
            @Parameter(description = "Optional coastal state or UT filter", example = "Kerala")
            @RequestParam(required = false) String state,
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
                      "Create a new fishing harbour entry with geographic coordinates. `code`, `name`, `country`, and `active` are required."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Harbour master record creation payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = HarbourRequest.class),
            examples = {
                @ExampleObject(
                    name = "Create Harbour with Coordinates",
                    summary = "Full harbour payload with GPS coordinates",
                    value = """
                    {
                      "code": "HBR-COCHIN-01",
                      "name": "Cochin Fisheries Harbour",
                      "state": "Kerala",
                      "country": "INDIA",
                      "latitude": 9.931233,
                      "longitude": 76.267304,
                      "active": true
                    }
                    """
                ),
                @ExampleObject(
                    name = "Create Minimal Harbour",
                    summary = "Required fields only",
                    value = """
                    {
                      "code": "HBR-VIZAG-01",
                      "name": "Visakhapatnam Fishing Harbour",
                      "country": "INDIA",
                      "active": true
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Harbour created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Harbour with the same code already exists")
    })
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
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Updated harbour master record payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = HarbourRequest.class),
            examples = {
                @ExampleObject(
                    name = "Update Harbour",
                    summary = "Update harbour coordinates and metadata",
                    value = """
                    {
                      "code": "HBR-COCHIN-01",
                      "name": "Cochin Fisheries Harbour (Thoppumpady)",
                      "state": "Kerala",
                      "country": "INDIA",
                      "latitude": 9.939500,
                      "longitude": 76.261000,
                      "active": true
                    }
                    """
                ),
                @ExampleObject(
                    name = "Deactivate Harbour",
                    summary = "Mark harbour inactive",
                    value = """
                    {
                      "code": "HBR-COCHIN-01",
                      "name": "Cochin Fisheries Harbour",
                      "state": "Kerala",
                      "country": "INDIA",
                      "active": false
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Harbour updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Harbour not found with given UUID"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Another harbour with the same code already exists")
    })
    public ResponseEntity<ApiResponse<HarbourResponse>> updateHarbour(
            @Parameter(description = "UUID of the harbour to update", required = true, example = "4ba85f64-5717-4562-b3fc-2c963f66afa7")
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
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Harbour details fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Harbour not found with given UUID")
    })
    public ResponseEntity<ApiResponse<HarbourResponse>> getHarbourById(
            @Parameter(description = "UUID of the harbour", required = true, example = "4ba85f64-5717-4562-b3fc-2c963f66afa7")
            @PathVariable UUID id) {
        log.info("REST GET /api/v1/harbours/{}", id);
        HarbourResponse response = harbourService.getHarbourById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Harbour details fetched successfully"));
    }
}
