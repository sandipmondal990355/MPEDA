package com.mpeda.app.controller;

import com.mpeda.app.dto.request.VesselRequest;
import com.mpeda.app.dto.request.VesselUpdateRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.OwnerVesselsResponse;
import com.mpeda.app.dto.response.VesselOwnerDto;
import com.mpeda.app.dto.response.VesselResponse;
import com.mpeda.app.dto.response.VesselTripCatchSummaryResponse;
import com.mpeda.app.dto.response.VesselTripSummaryDto;
import com.mpeda.app.entity.enums.VesselStatus;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.security.SecurityUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.mpeda.app.service.VesselService;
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
@RequestMapping("/api/v1/vessels")
@RequiredArgsConstructor
@Tag(name = "Vessel Management", description = "Endpoints for managing fishing vessel master data")
public class VesselController {

    private final VesselService vesselService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
            summary = "Search vessels [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Search & list vessels filtered by registration number, name, owner ID, and status."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Vessels retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid query parameter or sort field"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<PagedResponse<VesselResponse>>> searchVessels(
            @Parameter(description = "Optional partial/full maritime registration number filter", example = "IND-KL-02")
            @RequestParam(required = false) String registrationNo,
            @Parameter(description = "Optional vessel name search filter", example = "Ocean Sagar")
            @RequestParam(required = false) String name,
            @Parameter(description = "Optional vessel owner UUID filter", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
            @RequestParam(required = false) UUID ownerId,
            @Parameter(description = "Optional vessel status filter (ACTIVE, INACTIVE, SUSPENDED, REJECT)", example = "ACTIVE")
            @RequestParam(required = false) VesselStatus status,
            @Parameter(description = "Zero-based page index (default: 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (default: 20)", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Entity field name to sort by (default: name)", example = "name")
            @RequestParam(defaultValue = "name") String sortBy,
            @Parameter(description = "Sort direction: ASC or DESC (default: ASC)", example = "ASC", schema = @Schema(allowableValues = {"ASC", "DESC"}, defaultValue = "ASC"))
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.info("REST GET /api/v1/vessels - regNo='{}', name='{}', ownerId={}, status={}, page={}, size={}", registrationNo, name, ownerId, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PagedResponse<VesselResponse> response = vesselService.searchVessels(registrationNo, name, ownerId, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Vessels retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_VESSEL_WRITE)
    @Operation(
            summary = "Create vessel [🔒 VESSEL_WRITE]",
            description = SecurityRoles.SWAGGER_VESSEL_WRITE +
                    "Create a new fishing vessel entry with registration and licensing details. `registrationNo`, `name`, `ownerId`, `flagCountry`, and `status` are required."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Fishing vessel registration payload",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = VesselRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Full Vessel Registration",
                                    summary = "Register active vessel with home port and gear UUIDs",
                                    value = """
                                    {
                                      "registrationNo": "IND-KL-02-MM-1042",
                                      "name": "Ocean Sagar Pride",
                                      "imoNo": "IMO9876543",
                                      "ownerId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                                      "flagCountry": "INDIA",
                                      "licenseNo": "FISH/EXP/LIC/2026/089",
                                      "size": "12 m",
                                      "callSign": "VWXY",
                                      "address": "123 Ocean Drive, Kochi, Kerala, India",
                                      "fishingGear": ["3fa85f64-5717-4562-b3fc-2c963f66afa6"],
                                      "homePort": "4ba85f64-5717-4562-b3fc-2c963f66afa7",
                                      "status": "ACTIVE"
                                    }
                                    """
                            ),
                            @ExampleObject(
                                    name = "Minimal Vessel Registration",
                                    summary = "Required fields only",
                                    value = """
                                    {
                                      "registrationNo": "IND-KL-02-MM-1043",
                                      "name": "Sea Star",
                                      "ownerId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                                      "flagCountry": "INDIA",
                                      "status": "ACTIVE"
                                    }
                                    """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Vessel created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, MPEDA_OFFICER, OPERATOR, or VESSEL_OPERATOR role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Vessel with the same registration number or license number already exists")
    })
    public ResponseEntity<ApiResponse<VesselResponse>> createVessel(@Valid @RequestBody VesselRequest request) {
        log.info("REST POST /api/v1/vessels - RegNo: {}", request.getRegistrationNo());
        VesselResponse response = vesselService.createVessel(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Vessel created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_VESSEL_WRITE)
    @Operation(
            summary = "Update vessel [🔒 VESSEL_WRITE]",
            description = SecurityRoles.SWAGGER_VESSEL_WRITE +
                    "Update existing fishing vessel details by ID."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Updated fishing vessel payload",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = VesselUpdateRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Update Vessel Details",
                                    summary = "Update vessel registration/license/gears with ACTIVE status",
                                    value = """
                                    {
                                      "registrationNo": "IND-KL-02-MM-1042",
                                      "name": "Ocean Sagar Pride II",
                                      "imoNo": "IMO9876543",
                                      "ownerId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                                      "flagCountry": "INDIA",
                                      "licenseNo": "FISH/EXP/LIC/2026/089-R1",
                                      "size": "14 m",
                                      "callSign": "VWXY",
                                      "fishingGear": ["3fa85f64-5717-4562-b3fc-2c963f66afa6"],
                                      "address": "123 Ocean Drive, Kochi, Kerala, India",
                                      "homePort": "4ba85f64-5717-4562-b3fc-2c963f66afa7",
                                      "status": "ACTIVE"
                                    }
                                    """
                            ),
                            @ExampleObject(
                                    name = "Suspend Vessel",
                                    summary = "Update vessel status to SUSPENDED",
                                    value = """
                                    {
                                      "registrationNo": "IND-KL-02-MM-1042",
                                      "name": "Ocean Sagar Pride",
                                      "ownerId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                                      "flagCountry": "INDIA",
                                      "status": "SUSPENDED"
                                    }
                                    """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Vessel updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, MPEDA_OFFICER, OPERATOR, or VESSEL_OPERATOR role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Vessel not found with given UUID"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Another vessel with the same registration number, IMO number, or license number already exists")
    })
    public ResponseEntity<ApiResponse<VesselResponse>> updateVessel(
            @Parameter(description = "UUID of the vessel to update", required = true, example = "8fa85f64-5717-4562-b3fc-2c963f66afa6")
            @PathVariable UUID id,
            @Valid @RequestBody VesselUpdateRequest request) {

        log.info("REST PUT /api/v1/vessels/{} - Name: {}", id, request.getName());
        VesselResponse response = vesselService.updateVessel(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Vessel updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
            summary = "Get vessel by ID [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Retrieve single vessel details by UUID."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Vessel details fetched successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Vessel not found with given UUID")
    })
    public ResponseEntity<ApiResponse<VesselResponse>> getVesselById(
            @Parameter(description = "UUID of the vessel", required = true, example = "8fa85f64-5717-4562-b3fc-2c963f66afa6")
            @PathVariable UUID id) {
        log.info("REST GET /api/v1/vessels/{}", id);
        VesselResponse response = vesselService.getVesselById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Vessel details fetched successfully"));
    }

    @GetMapping({ "/{id}/trip-catch-summary", "/{id}/summary" })
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
            summary = "Get vessel trip and catch summary [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Retrieves total trips for the vessel and total catch record count per trip (flow: vessel -> trips -> catch records). Total catch is reported in count, not in kg."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Vessel trip and catch summary retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Provided tripId filter does not belong to the specified vessel"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Vessel not found with given UUID"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "502", description = "Bad Gateway - Downstream Vessel-Trip, Catch, or Document service error")
    })
    public ResponseEntity<ApiResponse<VesselTripCatchSummaryResponse>> getVesselTripCatchSummary(
            @Parameter(description = "UUID of the vessel", required = true, example = "8fa85f64-5717-4562-b3fc-2c963f66afa6")
            @PathVariable UUID id,
            @Parameter(description = "Optional trip UUID to scope the catch summary to a single trip", example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
            @RequestParam(required = false) UUID tripId) {
        log.info("REST GET /api/v1/vessels/{}/trip-catch-summary - tripId filter: {}", id, tripId);
        VesselTripCatchSummaryResponse response = vesselService.getVesselTripCatchSummary(id, tripId);
        return ResponseEntity.ok(ApiResponse.success(response, "Vessel trip and catch summary retrieved successfully"));
    }

    @GetMapping("/owner/{ownerId}/trip-catch-summary")
    @PreAuthorize(SecurityRoles.HAS_CAPTAIN)
    @Operation(
            summary = "Get owner's vessels without an active trip [🔒 SUPER_ADMIN, ADMIN, CAPTAIN]",
            description = SecurityRoles.SWAGGER_CAPTAIN +
                    "Returns the owner's details (taken from the CAPTAIN token claims, once) and a paginated list of the owner's " +
                    "vessels that have no ACTIVE trip (each with its total trip count, no trip list). The response also carries " +
                    "the owner's signatureDocument (OWNER_SIGNATURE) fetched from Document-Service by vesselId (resourceId)."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Owner vessels retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid pagination or sort parameter"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or CAPTAIN role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "502", description = "Bad Gateway - Downstream Vessel-Trip or Document service error")
    })
    public ResponseEntity<ApiResponse<OwnerVesselsResponse>> getOwnerVesselsWithoutActiveTrip(
            @Parameter(description = "UUID of the vessel owner", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
            @PathVariable UUID ownerId,
            @Parameter(description = "Zero-based page index (default: 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (default: 20)", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Entity field name to sort by (default: name)", example = "name")
            @RequestParam(defaultValue = "name") String sortBy,
            @Parameter(description = "Sort direction: ASC or DESC (default: ASC)", example = "ASC", schema = @Schema(allowableValues = {"ASC", "DESC"}, defaultValue = "ASC"))
            @RequestParam(defaultValue = "ASC") String sortDir) {
        log.info("REST GET /api/v1/vessels/owner/{}/trip-catch-summary - page={}, size={}", ownerId, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        OwnerVesselsResponse response = vesselService.getVesselsWithoutActiveTripByOwner(ownerId, pageable);
        response.setOwner(resolveOwnerFromToken(ownerId));
        return ResponseEntity.ok(ApiResponse.success(response, "Owner vessels retrieved successfully"));
    }

    /** Builds the (single) owner's details from the CAPTAIN JWT claims; null if the token has none. */
    private VesselOwnerDto resolveOwnerFromToken(UUID ownerId) {
        JsonNode claims = SecurityUtils.getCurrentClaims().orElse(null);
        if (claims == null) {
            log.warn("No JWT claims available - owner details omitted");
            return null;
        }
        log.debug("Token claims for owner details: {}", claims);
        String idClaim = claims.path("vesselOwnerId").asText(null);
        return VesselOwnerDto.builder()
                .ownerId(idClaim != null ? UUID.fromString(idClaim) : ownerId)
                .firstName(claims.path("vesselOwnerFirstName").asText(null))
                .middleName(claims.path("vesselOwnerMiddleName").asText(null))
                .lastName(claims.path("vesselOwnerLastName").asText(null))
                .mobileNumber(claims.path("vesselOwnerMobileNumber").asText(null))
                .email(claims.path("vesselOwnerEmail").asText(null))
                .build();
    }

    @GetMapping("/{id}/trips/{tripId}/catch-summary")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
            summary = "Get catch summary for a specific vessel trip [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Retrieves catch record count and details for a specific trip belonging to the given vessel."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Trip catch summary retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Specified trip does not belong to the given vessel"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Vessel not found with given UUID"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "502", description = "Bad Gateway - Downstream Vessel-Trip or Catch service error")
    })
    public ResponseEntity<ApiResponse<VesselTripSummaryDto>> getTripCatchSummary(
            @Parameter(description = "UUID of the vessel", required = true, example = "8fa85f64-5717-4562-b3fc-2c963f66afa6")
            @PathVariable UUID id,
            @Parameter(description = "UUID of the trip belonging to the vessel", required = true, example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
            @PathVariable UUID tripId) {
        log.info("REST GET /api/v1/vessels/{}/trips/{}/catch-summary", id, tripId);
        VesselTripSummaryDto response = vesselService.getTripCatchSummary(id, tripId);
        return ResponseEntity.ok(ApiResponse.success(response, "Trip catch summary retrieved successfully"));
    }
}
