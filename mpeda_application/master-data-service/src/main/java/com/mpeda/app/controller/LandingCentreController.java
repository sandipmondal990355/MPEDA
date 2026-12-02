package com.mpeda.app.controller;

import com.mpeda.app.dto.request.LandingCentreRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.LandingCentreResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.service.LandingCentreService;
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
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Landing centres retrieved successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid query parameter or sort field"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<PagedResponse<LandingCentreResponse>>> listLandingCentres(
            @Parameter(description = "Optional parent harbour UUID filter", example = "4ba85f64-5717-4562-b3fc-2c963f66afa7")
            @RequestParam(required = false) UUID harbourId,
            @Parameter(description = "Optional search keyword matching landing centre code or name", example = "Munambam")
            @RequestParam(required = false) String search,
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
                      "Create a new landing centre entry linked to a parent harbour. `harbourId`, `code`, `name`, and `active` are required."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Landing centre creation payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = LandingCentreRequest.class),
            examples = {
                @ExampleObject(
                    name = "Create Landing Centre with Coordinates",
                    summary = "Full landing centre payload",
                    value = """
                    {
                      "harbourId": "4ba85f64-5717-4562-b3fc-2c963f66afa7",
                      "code": "LC-MUNAMBAM-01",
                      "name": "Munambam Mini Landing Quay",
                      "latitude": 10.183421,
                      "longitude": 76.174823,
                      "active": true
                    }
                    """
                ),
                @ExampleObject(
                    name = "Create Minimal Landing Centre",
                    summary = "Required fields only",
                    value = """
                    {
                      "harbourId": "4ba85f64-5717-4562-b3fc-2c963f66afa7",
                      "code": "LC-VYPEEN-02",
                      "name": "Vypeen Landing Point",
                      "active": true
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Landing centre created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Parent harbour not found with given harbourId"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Landing centre with the same code already exists")
    })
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
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Updated landing centre payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = LandingCentreRequest.class),
            examples = {
                @ExampleObject(
                    name = "Update Landing Centre",
                    summary = "Update name, coordinates, or parent harbour",
                    value = """
                    {
                      "harbourId": "4ba85f64-5717-4562-b3fc-2c963f66afa7",
                      "code": "LC-MUNAMBAM-01",
                      "name": "Munambam Main Landing Quay",
                      "latitude": 10.184100,
                      "longitude": 76.175200,
                      "active": true
                    }
                    """
                ),
                @ExampleObject(
                    name = "Deactivate Landing Centre",
                    summary = "Mark landing centre inactive",
                    value = """
                    {
                      "harbourId": "4ba85f64-5717-4562-b3fc-2c963f66afa7",
                      "code": "LC-MUNAMBAM-01",
                      "name": "Munambam Mini Landing Quay",
                      "active": false
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Landing centre updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Landing centre or parent harbour not found with given UUID"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Another landing centre with the same code already exists")
    })
    public ResponseEntity<ApiResponse<LandingCentreResponse>> updateLandingCentre(
            @Parameter(description = "UUID of the landing centre to update", required = true, example = "6fa85f64-5717-4562-b3fc-2c963f66afa9")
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
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Landing centre details fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Landing centre not found with given UUID")
    })
    public ResponseEntity<ApiResponse<LandingCentreResponse>> getLandingCentreById(
            @Parameter(description = "UUID of the landing centre", required = true, example = "6fa85f64-5717-4562-b3fc-2c963f66afa9")
            @PathVariable UUID id) {
        log.info("REST GET /api/v1/landing-centres/{}", id);
        LandingCentreResponse response = landingCentreService.getLandingCentreById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Landing centre details fetched successfully"));
    }
}
