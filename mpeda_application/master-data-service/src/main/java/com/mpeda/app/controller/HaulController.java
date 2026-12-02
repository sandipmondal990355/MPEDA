package com.mpeda.app.controller;

import com.mpeda.app.dto.request.HaulRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.HaulResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.entity.enums.HaulStatus;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.HaulService;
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
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/hauls")
@RequiredArgsConstructor
@Tag(name = "Haul Management", description = "Endpoints for managing haul master data")
public class HaulController {

    private final HaulService haulService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "List hauls [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve paginated list of hauls, optionally filtered by haul number/name search, trip, gear, area code and status."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Hauls retrieved successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid query parameter or sort field"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<PagedResponse<HaulResponse>>> listHauls(
            @Parameter(description = "Optional search keyword matching haul number or haul name", example = "HAUL-2026")
            @RequestParam(required = false) String search,
            @Parameter(description = "Optional trip UUID filter", example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
            @RequestParam(required = false) UUID tripId,
            @Parameter(description = "Optional fishing gear UUID filter", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
            @RequestParam(required = false) UUID gearId,
            @Parameter(description = "Optional FAO fishing area code filter", example = "FAO-51")
            @RequestParam(required = false) String areaCode,
            @Parameter(description = "Optional haul status filter (OPEN, CLOSED)", example = "OPEN")
            @RequestParam(required = false) HaulStatus status,
            @Parameter(description = "Zero-based page index (default: 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (default: 20)", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Entity field name to sort by (default: startedAt)", example = "startedAt")
            @RequestParam(defaultValue = "startedAt") String sortBy,
            @Parameter(description = "Sort direction: ASC or DESC (default: DESC)", example = "DESC", schema = @Schema(allowableValues = {"ASC", "DESC"}, defaultValue = "DESC"))
            @RequestParam(defaultValue = "DESC") String sortDir) {

        log.info("REST GET /api/v1/hauls - search={}, tripId={}, gearId={}, areaCode={}, status={}, page={}, size={}",
                search, tripId, gearId, areaCode, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PagedResponse<HaulResponse> response = haulService.listHauls(search, tripId, gearId, areaCode, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Hauls retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_VESSEL_WRITE)
    @Operation(
        summary = "Create haul [🔒 VESSEL_WRITE]",
        description = SecurityRoles.SWAGGER_VESSEL_WRITE +
                      "Create a new haul master data entry. `name` and `haulNo` are mandatory; `status` defaults to `OPEN`."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Haul creation payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = HaulRequest.class),
            examples = {
                @ExampleObject(
                    name = "Open New Haul",
                    summary = "Create an OPEN haul linked to a trip and fishing gear",
                    value = """
                    {
                      "name": "Morning Haul 1",
                      "tripId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
                      "haulNo": "HAUL-2026-0001",
                      "gearId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                      "startedAt": "2026-11-03T06:30:00+05:30",
                      "areaCode": "FAO-51",
                      "status": "OPEN"
                    }
                    """
                ),
                @ExampleObject(
                    name = "Create Completed (Closed) Haul",
                    summary = "Create a CLOSED haul with both start and end timestamps",
                    value = """
                    {
                      "name": "Afternoon Haul 2",
                      "tripId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
                      "haulNo": "HAUL-2026-0002",
                      "gearId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                      "startedAt": "2026-11-03T13:00:00+05:30",
                      "endedAt": "2026-11-03T16:15:00+05:30",
                      "areaCode": "FAO-51",
                      "status": "CLOSED"
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Haul created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed, malformed JSON, or endedAt is before startedAt"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, MPEDA_OFFICER, OPERATOR, or VESSEL_OPERATOR role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Referenced fishing gear not found with given gearId"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Database constraint violation (e.g., duplicate haul number)")
    })
    public ResponseEntity<ApiResponse<HaulResponse>> createHaul(@Valid @RequestBody HaulRequest request) {
        log.info("REST POST /api/v1/hauls - HaulNo: {}", request.getHaulNo());
        HaulResponse response = haulService.createHaul(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Haul created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_VESSEL_WRITE)
    @Operation(
        summary = "Update haul [🔒 VESSEL_WRITE]",
        description = SecurityRoles.SWAGGER_VESSEL_WRITE +
                      "Update an existing haul by ID."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Updated haul payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = HaulRequest.class),
            examples = {
                @ExampleObject(
                    name = "Close Haul",
                    summary = "Update haul with end time and set status to CLOSED",
                    value = """
                    {
                      "name": "Morning Haul 1",
                      "tripId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
                      "haulNo": "HAUL-2026-0001",
                      "gearId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                      "startedAt": "2026-11-03T06:30:00+05:30",
                      "endedAt": "2026-11-03T09:45:00+05:30",
                      "areaCode": "FAO-51",
                      "status": "CLOSED"
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Haul updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed, malformed JSON, or endedAt is before startedAt"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, MPEDA_OFFICER, OPERATOR, or VESSEL_OPERATOR role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Haul or referenced fishing gear not found with given UUID"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Database constraint violation")
    })
    public ResponseEntity<ApiResponse<HaulResponse>> updateHaul(
            @Parameter(description = "UUID of the haul to update", required = true, example = "8d1f7789-7425-40de-944b-e07fc1f90ae8")
            @PathVariable UUID id,
            @Valid @RequestBody HaulRequest request) {

        log.info("REST PUT /api/v1/hauls/{} - HaulNo: {}", id, request.getHaulNo());
        HaulResponse response = haulService.updateHaul(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Haul updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get haul by ID [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve single haul details by UUID."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Haul details fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Haul not found with given UUID")
    })
    public ResponseEntity<ApiResponse<HaulResponse>> getHaulById(
            @Parameter(description = "UUID of the haul", required = true, example = "8d1f7789-7425-40de-944b-e07fc1f90ae8")
            @PathVariable UUID id) {
        log.info("REST GET /api/v1/hauls/{}", id);
        HaulResponse response = haulService.getHaulById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Haul details fetched successfully"));
    }
}
