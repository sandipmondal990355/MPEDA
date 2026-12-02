package com.mpeda.app.controller;

import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.lot.CreateLotRequest;
import com.mpeda.app.dto.lot.LotResponse;
import com.mpeda.app.dto.lot.UpdateLotRequest;
import com.mpeda.app.enums.LotStatus;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.sevice.LotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/lots")
@RequiredArgsConstructor
@Validated
@Tag(
        name = "Lot Management",
        description = "Endpoints for creating, updating, searching, and deleting commercial seafood lots allocated from landings"
)
public class LotController {

    private final LotService lotService;

    // 9. Create lot
    @Operation(
            summary = "Create a commercial lot from a landing [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Creates a new commercial lot in `CREATED` status from a non-`REJECTED` landing.
                    If `items` are omitted/empty, stock is auto-allocated FIFO (oldest catch first by `caughtAt`, then `createdAt`) from landing items matching `unit` (default `KG`).
                    If `items` are provided explicitly, each `catchId` must belong to the landing, match the lot unit, not exceed unallocated landing stock, and sum exactly to `quantity`.
                    Idempotent when `lotNo` already exists with matching `landingId`, `quantity`, and `unit`.

                    Intended stakeholder roles: `PROCESSING_UNIT`, `EXPORTER`, `AGENT`, `MPEDA_OFFICER`.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Lot creation payload (supports FIFO auto-allocation or explicit catch allocations)",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CreateLotRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Auto-Allocated Lot (FIFO)",
                                    summary = "Omit items to auto-allocate oldest catch stock first",
                                    value = """
                                            {
                                              "landingId": "99999999-9999-9999-9999-999999999999",
                                              "lotNo": "LOT-KOC-20260416-001",
                                              "quantity": 200.000,
                                              "unit": "KG"
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Explicit Catch Allocation Lot",
                                    summary = "Specify exact catch quantities summing to lot quantity",
                                    value = """
                                            {
                                              "landingId": "99999999-9999-9999-9999-999999999999",
                                              "lotNo": "LOT-KOC-20260416-002",
                                              "quantity": 200.000,
                                              "unit": "KG",
                                              "items": [
                                                {
                                                  "catchId": "55555555-5555-5555-5555-555555555555",
                                                  "quantity": 120.000,
                                                  "unit": "KG"
                                                },
                                                {
                                                  "catchId": "55555555-5555-5555-5555-555555555556",
                                                  "quantity": 80.000,
                                                  "unit": "KG"
                                                }
                                              ]
                                            }
                                            """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Lot created (or idempotent replay returned)"),
            @ApiResponse(responseCode = "400", description = "Validation error, landing not found, duplicate catch in items, unit mismatch, or item sum != lot quantity"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "409", description = "Conflict - Duplicate lotNo with different payload, REJECTED landing, or insufficient available stock")
    })
    @PostMapping
    public ResponseEntity<LotResponse> createLot(@Valid @RequestBody CreateLotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lotService.createLot(request));
    }

    // Search lots
    @Operation(
            summary = "Search commercial lots [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves a paginated list of lots sorted by `createdAt` descending, optionally filtered by `landingId` and `status`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Paginated lots retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid filter parameter or pagination bounds (page >= 0, 1 <= size <= 100)"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping
    public ResponseEntity<PageResponse<LotResponse>> searchLots(
            @Parameter(description = "Optional filter by source landing UUID", example = "99999999-9999-9999-9999-999999999999")
            @RequestParam(value = "landingId", required = false) UUID landingId,
            @Parameter(
                    description = "Optional filter by lot status (CREATED, AVAILABLE, PARTIALLY_ALLOCATED, FULLY_ALLOCATED, CLOSED)",
                    schema = @Schema(implementation = LotStatus.class),
                    example = "AVAILABLE"
            )
            @RequestParam(value = "status", required = false) LotStatus status,
            @Parameter(description = "Zero-based page index (minimum 0, default 0)", example = "0")
            @RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1 to 100, default 20)", example = "20")
            @RequestParam(value = "size", defaultValue = "20") @Min(1) @Max(100) int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(lotService.searchLots(landingId, status, pageable));
    }

    // 10. Get lot
    @Operation(
            summary = "Get lot by ID [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves full details of a commercial lot including its allocated catch items.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lot retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format for lotId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Lot not found")
    })
    @GetMapping("/{lotId}")
    public ResponseEntity<LotResponse> getLot(
            @Parameter(
                    description = "UUID of the commercial lot",
                    required = true,
                    example = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"
            )
            @PathVariable("lotId") UUID lotId) {
        return ResponseEntity.ok(lotService.getLot(lotId));
    }

    // Update lot / change status
    @Operation(
            summary = "Update lot allocation or transition status [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Updates a lot's `quantity`, `unit`, and/or `items` (only allowed while lot status is `CREATED`) and/or transitions its `status`.
                    At least one field must be provided. Allowed status transitions: `CREATED -> AVAILABLE`, `CREATED -> CLOSED`, `AVAILABLE -> CLOSED`.

                    Intended stakeholder roles: `PROCESSING_UNIT`, `EXPORTER`, `MPEDA_OFFICER`.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Lot update and/or status transition payload",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = UpdateLotRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Update Lot Quantity (CREATED only)",
                                    summary = "Re-allocate lot quantity using FIFO while in CREATED status",
                                    value = """
                                            {
                                              "quantity": 220.000,
                                              "unit": "KG"
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Make Lot AVAILABLE",
                                    summary = "Transition lot from CREATED to AVAILABLE",
                                    value = """
                                            {
                                              "status": "AVAILABLE"
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Close Lot",
                                    summary = "Transition lot from CREATED or AVAILABLE to CLOSED",
                                    value = """
                                            {
                                              "status": "CLOSED"
                                            }
                                            """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lot updated successfully"),
            @ApiResponse(responseCode = "400", description = "Empty update payload, invalid allocation items, or unit mismatch"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Lot not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - Editing non-CREATED lot, invalid status transition, or insufficient available stock")
    })
    @PutMapping("/{lotId}")
    public ResponseEntity<LotResponse> updateLot(
            @Parameter(
                    description = "UUID of the commercial lot",
                    required = true,
                    example = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"
            )
            @PathVariable("lotId") UUID lotId,
            @Valid @RequestBody UpdateLotRequest request) {
        return ResponseEntity.ok(lotService.updateLot(lotId, request));
    }

    // Delete lot
    @Operation(
            summary = "Delete a CREATED lot [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Deletes a lot and cascades deletion to its lot items. Only lots in `CREATED` status can be deleted.

                    Intended stakeholder roles: `PROCESSING_UNIT`, `MPEDA_OFFICER`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Lot deleted successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format for lotId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Lot not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - Only CREATED lots can be deleted")
    })
    @DeleteMapping("/{lotId}")
    public ResponseEntity<Void> deleteLot(
            @Parameter(
                    description = "UUID of the CREATED lot to delete",
                    required = true,
                    example = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"
            )
            @PathVariable("lotId") UUID lotId) {
        lotService.deleteLot(lotId);
        return ResponseEntity.noContent().build();
    }
}