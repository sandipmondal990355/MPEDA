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
    public ResponseEntity<ApiResponse<PagedResponse<VesselResponse>>> searchVessels(
            @RequestParam(required = false) String registrationNo,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) UUID ownerId,
            @RequestParam(required = false) VesselStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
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
                    "Create a new fishing vessel entry with registration and licensing details."
    )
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
    public ResponseEntity<ApiResponse<VesselResponse>> updateVessel(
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
    public ResponseEntity<ApiResponse<VesselResponse>> getVesselById(@PathVariable UUID id) {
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
    public ResponseEntity<ApiResponse<VesselTripCatchSummaryResponse>> getVesselTripCatchSummary(
            @PathVariable UUID id,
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
    public ResponseEntity<ApiResponse<OwnerVesselsResponse>> getOwnerVesselsWithoutActiveTrip(
            @PathVariable UUID ownerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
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
    public ResponseEntity<ApiResponse<VesselTripSummaryDto>> getTripCatchSummary(
            @PathVariable UUID id,
            @PathVariable UUID tripId) {
        log.info("REST GET /api/v1/vessels/{}/trips/{}/catch-summary", id, tripId);
        VesselTripSummaryDto response = vesselService.getTripCatchSummary(id, tripId);
        return ResponseEntity.ok(ApiResponse.success(response, "Trip catch summary retrieved successfully"));
    }
}
