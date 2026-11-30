package com.mpeda.app.controller;

import com.mpeda.app.dto.request.ReleaseAllocationRequest;
import com.mpeda.app.dto.request.ReserveAllocationRequest;
import com.mpeda.app.dto.response.AllocationResponse;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.AllocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/allocations")
@RequiredArgsConstructor
@Tag(name = "Allocations", description = "Endpoints for atomic reservation, confirmation, and release of catch lot quantities")
public class AllocationController {

    private final AllocationService allocationService;

    @PostMapping("/reserve")
    @PreAuthorize(SecurityRoles.HAS_ALLOCATION_WRITE)
    @Operation(
        summary = "Atomically reserve quantity [🔒 MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, AGENT]",
        description = "**Required Roles:** `ROLE_MPEDA_OFFICER`, `ROLE_EXPORTER`, `ROLE_PROCESSING_UNIT`, or `ROLE_AGENT`\n\n" +
                      "Reserves lot quantity atomically for a buyer using idempotency check to avoid double-allocation."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Quantity reserved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed / Insufficient balance"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict / Idempotency key mismatch")
    })
    public ResponseEntity<ApiResponse<AllocationResponse>> reserveAllocation(
            @Valid @RequestBody ReserveAllocationRequest request
    ) {
        log.info("REST request to reserve quantity: {} for lot: {}, buyer: {}, idempotencyKey: {}",
                request.getQuantity(), request.getSourceLotId(), request.getBuyerId(), request.getIdempotencyKey());
        AllocationResponse response = allocationService.reserveAllocation(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Quantity reserved successfully"), HttpStatus.CREATED);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize(SecurityRoles.HAS_ALLOCATION_WRITE)
    @Operation(
        summary = "Confirm allocation [🔒 MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, AGENT]",
        description = "**Required Roles:** `ROLE_MPEDA_OFFICER`, `ROLE_EXPORTER`, `ROLE_PROCESSING_UNIT`, or `ROLE_AGENT`\n\n" +
                      "Transitions reserved lot quantity to confirmed allocation."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Allocation confirmed successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Allocation not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict / Invalid state transition")
    })
    public ResponseEntity<ApiResponse<AllocationResponse>> confirmAllocation(
            @Parameter(description = "Allocation UUID") @PathVariable UUID id
    ) {
        log.info("REST request to confirm allocation: {}", id);
        AllocationResponse response = allocationService.confirmAllocation(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Allocation confirmed successfully"));
    }

    @PostMapping("/{id}/release")
    @PreAuthorize(SecurityRoles.HAS_ALLOCATION_WRITE)
    @Operation(
        summary = "Release allocation [🔒 MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, AGENT]",
        description = "**Required Roles:** `ROLE_MPEDA_OFFICER`, `ROLE_EXPORTER`, `ROLE_PROCESSING_UNIT`, or `ROLE_AGENT`\n\n" +
                      "Releases reserved quantity back to available inventory."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Allocation released successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Allocation not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict / Invalid state transition")
    })
    public ResponseEntity<ApiResponse<AllocationResponse>> releaseAllocation(
            @Parameter(description = "Allocation UUID") @PathVariable UUID id,
            @RequestBody(required = false) ReleaseAllocationRequest request
    ) {
        log.info("REST request to release allocation: {}", id);
        AllocationResponse response = allocationService.releaseAllocation(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Allocation released successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get allocation by ID [🔒 ANY_STAKEHOLDER]",
        description = "**Required Roles:** Any authenticated stakeholder (`MPEDA_OFFICER`, `VESSEL_OPERATOR`, `AGENT`, `EXPORTER`, `PROCESSING_UNIT`)\n\n" +
                      "Retrieves allocation reservation record details."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Allocation retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Allocation not found")
    })
    public ResponseEntity<ApiResponse<AllocationResponse>> getAllocation(
            @Parameter(description = "Allocation UUID") @PathVariable UUID id
    ) {
        log.info("REST request to get allocation: {}", id);
        AllocationResponse response = allocationService.getAllocationById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Allocation retrieved successfully"));
    }
}
