package com.mpeda.app.controller;

import com.mpeda.app.dto.request.ReleaseAllocationRequest;
import com.mpeda.app.dto.request.ReserveAllocationRequest;
import com.mpeda.app.dto.response.AllocationResponse;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.AllocationService;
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
        description = "**Required Roles:** MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, or AGENT\n\n" +
                      "Reserves catch lot quantity atomically (using pessimistic row locking) for a buyer in `RESERVED` status and records a `RESERVE` entry in the quantity ledger. " +
                      "Uses `idempotencyKey` to safely return the existing reservation on duplicate retries; reusing the same key with different parameters returns `409 Conflict`."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Allocation reservation payload (* indicates mandatory fields)",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = ReserveAllocationRequest.class),
            examples = @ExampleObject(
                name = "Reserve Catch Lot Quantity",
                summary = "Reserve 100 KG for a buyer with idempotency key",
                value = """
                {
                  "sourceLotId": "33333333-3333-3333-3333-333333333333",
                  "buyerId": "22222222-2222-2222-2222-222222222222",
                  "quantity": 100.000,
                  "unit": "KG",
                  "idempotencyKey": "res-lot3333-20260615-001"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Quantity reserved successfully (or existing reservation returned idempotently)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed, missing lot balance record, or insufficient available quantity"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, or AGENT role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Idempotency key already used with different payload parameters")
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
        description = "**Required Roles:** MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, or AGENT\n\n" +
                      "Transitions a `RESERVED` allocation to `CONFIRMED`, shifting quantity from reserved to allocated balance and recording a `CONFIRM` ledger entry. " +
                      "Idempotent if already `CONFIRMED`; returns `409 Conflict` if the allocation is `RELEASED`."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Allocation confirmed successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Bad Request - Missing quantity balance record for source lot"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, or AGENT role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Allocation not found for the given UUID"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Cannot confirm an allocation with status RELEASED")
    })
    public ResponseEntity<ApiResponse<AllocationResponse>> confirmAllocation(
            @Parameter(description = "Allocation UUID", required = true, example = "55555555-5555-5555-5555-555555555555") @PathVariable UUID id
    ) {
        log.info("REST request to confirm allocation: {}", id);
        AllocationResponse response = allocationService.confirmAllocation(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Allocation confirmed successfully"));
    }

    @PostMapping("/{id}/release")
    @PreAuthorize(SecurityRoles.HAS_ALLOCATION_WRITE)
    @Operation(
        summary = "Release allocation [🔒 MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, AGENT]",
        description = "**Required Roles:** MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, or AGENT\n\n" +
                      "Releases a `RESERVED` quantity back to available lot inventory (`RELEASED`) and records a `RELEASE` ledger entry. " +
                      "Request body with release reason is optional. Idempotent if already `RELEASED`; returns `409 Conflict` if already `CONFIRMED`."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Optional release reason payload",
        required = false,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = ReleaseAllocationRequest.class),
            examples = {
                @ExampleObject(
                    name = "Release with Reason",
                    summary = "Release reservation with cancellation reason",
                    value = """
                    {
                      "reason": "Order cancelled by buyer"
                    }
                    """
                ),
                @ExampleObject(
                    name = "Release without Reason",
                    summary = "Empty payload when no reason is provided",
                    value = "{}"
                )
            }
        )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Allocation released successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Bad Request - Missing quantity balance record for source lot"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, or AGENT role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Allocation not found for the given UUID"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Cannot release an already CONFIRMED allocation")
    })
    public ResponseEntity<ApiResponse<AllocationResponse>> releaseAllocation(
            @Parameter(description = "Allocation UUID", required = true, example = "55555555-5555-5555-5555-555555555555") @PathVariable UUID id,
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
                      "Retrieves allocation reservation record details including current status (`RESERVED`, `CONFIRMED`, or `RELEASED`)."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Allocation retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Allocation not found for the given UUID")
    })
    public ResponseEntity<ApiResponse<AllocationResponse>> getAllocation(
            @Parameter(description = "Allocation UUID", required = true, example = "55555555-5555-5555-5555-555555555555") @PathVariable UUID id
    ) {
        log.info("REST request to get allocation: {}", id);
        AllocationResponse response = allocationService.getAllocationById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Allocation retrieved successfully"));
    }
}
