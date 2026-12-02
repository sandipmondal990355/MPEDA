package com.mpeda.app.controller;

import com.mpeda.app.dto.*;
import com.mpeda.app.enums.CatchStatus;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.sevice.CatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catches")
@RequiredArgsConstructor
@Validated
@Tag(
        name = "Catch Management",
        description = "Endpoints for recording, updating, submitting, searching, and offline-synchronizing marine catch records"
)
public class CatchController {

    private final CatchService catchService;

    // 1. Add catch (with lat/long)
    @Operation(
            summary = "Create catch records for a trip [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Creates one or more species catch records (1 to 50 items) for a fishing trip along with GPS coordinates.
                    Each created catch record receives an auto-generated `catchNo` (`CAT-YYYYMMDD-XXXXXX`), defaults `unit` to `KG` when blank,
                    and is persisted in `SUBMITTED` status. Duplicate `(speciesId, haulId)` pairs within the same request are rejected.

                    Intended stakeholder roles: `VESSEL_OPERATOR`, `AGENT`, `MPEDA_OFFICER`.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Catch creation payload with trip reference and species catch items (1-50 items)",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CreateCatchRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Single Species Catch",
                                    summary = "Record a single species catch with GPS and fishing gear",
                                    value = """
                                            {
                                              "tripId": "11111111-1111-1111-1111-111111111111",
                                              "catchDate": "2026-04-15",
                                              "items": [
                                                {
                                                  "speciesId": "22222222-2222-2222-2222-222222222222",
                                                  "quantity": 250.500,
                                                  "unit": "KG",
                                                  "haulId": "33333333-3333-3333-3333-333333333333",
                                                  "totalBox": 10,
                                                  "estimatedBoxWeight": 25.050,
                                                  "presentation": "WHOLE",
                                                  "caughtAt": "2026-04-15T06:30:00Z",
                                                  "fishingAreaCode": "FAO-51",
                                                  "latitude": 9.9312328,
                                                  "longitude": 76.2673041,
                                                  "fishingGear": ["44444444-4444-4444-4444-444444444444"]
                                                }
                                              ]
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Multi-Species Haul Catch",
                                    summary = "Record multiple species in the same request",
                                    value = """
                                            {
                                              "tripId": "11111111-1111-1111-1111-111111111111",
                                              "catchDate": "2026-04-15",
                                              "items": [
                                                {
                                                  "speciesId": "22222222-2222-2222-2222-222222222222",
                                                  "quantity": 180.000,
                                                  "unit": "KG",
                                                  "haulId": "33333333-3333-3333-3333-333333333333",
                                                  "latitude": 9.9312328,
                                                  "longitude": 76.2673041
                                                },
                                                {
                                                  "speciesId": "22222222-2222-2222-2222-222222222299",
                                                  "quantity": 95.250,
                                                  "haulId": "33333333-3333-3333-3333-333333333333",
                                                  "latitude": 9.9315000,
                                                  "longitude": 76.2678000
                                                }
                                              ]
                                            }
                                            """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Catch records created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error, malformed payload, or duplicate (speciesId, haulId) item"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "409", description = "Conflict - Data integrity constraint violation")
    })
    @PostMapping
    public ResponseEntity<List<CatchResponse>> createCatch(@Valid @RequestBody CreateCatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catchService.createCatch(request));
    }

    // 2. PUT: update one or many species (DRAFT only)
    @Operation(
            summary = "Batch update catch records [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Partially updates 1 to 50 catch records. Only catches in `DRAFT` or `SUBMITTED` status can be updated.
                    For each item, `catchId` and at least one updatable field are required, and `latitude` / `longitude` must be provided together.
                    Duplicate `catchId` entries within the same batch are rejected.

                    Intended stakeholder roles: `VESSEL_OPERATOR`, `AGENT`, `MPEDA_OFFICER`.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Array of 1 to 50 partial catch update payloads",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = UpdateCatchRequest.class)),
                    examples = {
                            @ExampleObject(
                                    name = "Update Quantity and Presentation",
                                    summary = "Update quantity, box count, and presentation",
                                    value = """
                                            [
                                              {
                                                "catchId": "55555555-5555-5555-5555-555555555555",
                                                "quantity": 275.000,
                                                "totalBox": 11,
                                                "presentation": "GUTTED"
                                              }
                                            ]
                                            """
                            ),
                            @ExampleObject(
                                    name = "Update GPS and Clear Gears",
                                    summary = "Update GPS pair and clear fishing gear list",
                                    value = """
                                            [
                                              {
                                                "catchId": "55555555-5555-5555-5555-555555555555",
                                                "latitude": 9.9400000,
                                                "longitude": 76.2700000,
                                                "fishingGear": []
                                              }
                                            ]
                                            """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Catch records updated successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed, empty update, duplicate catchId, or unpaired latitude/longitude"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "One or more catchId values not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - Catch is not in DRAFT or SUBMITTED status")
    })
    @PutMapping
    public ResponseEntity<List<CatchResponse>> updateCatches(
            @RequestBody @Size(min = 1, max = 50) List<@Valid UpdateCatchRequest> requests) {
        return ResponseEntity.ok(catchService.updateCatches(requests));
    }

    // 3. Submit one or many species (DRAFT -> SUBMITTED)
    @Operation(
            summary = "Submit catch records [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Transitions 1 to 50 catch records from `DRAFT` to `SUBMITTED`.
                    Already-`SUBMITTED` records are returned idempotently; catches in any other status (`VALIDATED`, `ALLOCATED`, `CLOSED`, `REJECTED`) return `409 Conflict`.

                    Intended stakeholder roles: `VESSEL_OPERATOR`, `AGENT`, `MPEDA_OFFICER`.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Array of 1 to 50 catch UUIDs to submit",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = UUID.class)),
                    examples = @ExampleObject(
                            name = "Submit Catch IDs",
                            value = """
                                    [
                                      "55555555-5555-5555-5555-555555555555",
                                      "55555555-5555-5555-5555-555555555556"
                                    ]
                                    """
                    )
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Catch records submitted successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed - list must contain 1 to 50 valid UUIDs"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "One or more catchId values not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - Catch is not in DRAFT or SUBMITTED status")
    })
    @PostMapping("/submit")
    public ResponseEntity<List<CatchResponse>> submitCatches(
            @RequestBody @Size(min = 1, max = 50) List<UUID> catchIds) {
        return ResponseEntity.ok(catchService.submitCatches(catchIds));
    }

    // Read: get one catch
    @Operation(
            summary = "Get catch record by ID [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves full details of a single catch record including resolved `speciesName`, fishing gears, and primary GPS coordinates.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Catch record retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format for catchId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Catch record not found")
    })
    @GetMapping("/{catchId}")
    public ResponseEntity<CatchResponse> getCatch(
            @Parameter(
                    description = "UUID of the catch record",
                    required = true,
                    example = "55555555-5555-5555-5555-555555555555"
            )
            @PathVariable("catchId") UUID catchId) {
        return ResponseEntity.ok(catchService.getCatch(catchId));
    }

    // Read: search catches
    @Operation(
            summary = "Search catch records [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves a paginated list of catch records sorted by `createdAt` descending, optionally filtered by `tripId`, `haulId`, and `status`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Paginated catch records retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid filter parameter or pagination bounds (page >= 0, 1 <= size <= 100)"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping
    public ResponseEntity<PageResponse<CatchResponse>> searchCatches(
            @Parameter(description = "Optional filter by fishing trip UUID", example = "11111111-1111-1111-1111-111111111111")
            @RequestParam(value = "tripId", required = false) UUID tripId,
            @Parameter(description = "Optional filter by fishing haul UUID", example = "33333333-3333-3333-3333-333333333333")
            @RequestParam(value = "haulId", required = false) UUID haulId,
            @Parameter(
                    description = "Optional filter by catch lifecycle status (DRAFT, SUBMITTED, VALIDATED, ALLOCATED, CLOSED, REJECTED)",
                    schema = @Schema(implementation = CatchStatus.class),
                    example = "SUBMITTED"
            )
            @RequestParam(value = "status", required = false) CatchStatus status,
            @Parameter(description = "Zero-based page index (minimum 0, default 0)", example = "0")
            @RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1 to 100, default 20)", example = "20")
            @RequestParam(value = "size", defaultValue = "20") @Min(1) @Max(100) int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(catchService.searchCatches(tripId, haulId, status, pageable));
    }

    // Read: get all species catch details by tripId
    @Operation(
            summary = "Get trip catch summary and species details [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves all species catch records and aggregated total quantity for a given `tripId`, optionally narrowed by `haulId` and/or `status`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Trip catches summary retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID or status parameter"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping("/trip/{tripId}")
    public ResponseEntity<TripCatchesResponse> getCatchesByTrip(
            @Parameter(
                    description = "UUID of the fishing trip",
                    required = true,
                    example = "11111111-1111-1111-1111-111111111111"
            )
            @PathVariable("tripId") UUID tripId,
            @Parameter(description = "Optional filter by fishing haul UUID", example = "33333333-3333-3333-3333-333333333333")
            @RequestParam(value = "haulId", required = false) UUID haulId,
            @Parameter(
                    description = "Optional filter by catch lifecycle status (DRAFT, SUBMITTED, VALIDATED, ALLOCATED, CLOSED, REJECTED)",
                    schema = @Schema(implementation = CatchStatus.class),
                    example = "SUBMITTED"
            )
            @RequestParam(value = "status", required = false) CatchStatus status) {
        return ResponseEntity.ok(catchService.getCatchesByTrip(tripId, haulId, status));
    }


    @Operation(
            summary = "Synchronize offline catch batch [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Processes an offline batch of 1 to 200 catch records captured on mobile/tablet devices.
                    Each record must provide a non-blank `clientTransactionId` for idempotency (`APPLIED`, `DUPLICATE`, or `REJECTED`).
                    Records missing `clientTransactionId` or having duplicate `(speciesId, haulId)` items are marked `REJECTED` in the response without failing the batch;
                    reusing a `clientTransactionId` for a different `tripId` rolls back the batch with `409 Conflict`.

                    Intended stakeholder roles: `VESSEL_OPERATOR`, `AGENT`, `MPEDA_OFFICER`.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Offline batch synchronization payload containing batch ID, device ID, and 1-200 catch records",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = OfflineSyncRequest.class),
                    examples = @ExampleObject(
                            name = "Offline Catch Batch Sync",
                            summary = "Sync offline catch records from vessel tablet",
                            value = """
                                    {
                                      "clientTransactionId": "BATCH-TAB01-20260415-001",
                                      "deviceId": "VESSEL-TAB-IND-KL-042",
                                      "records": [
                                        {
                                          "tripId": "11111111-1111-1111-1111-111111111111",
                                          "catchDate": "2026-04-15",
                                          "clientTransactionId": "TXN-TAB01-20260415-001",
                                          "items": [
                                            {
                                              "speciesId": "22222222-2222-2222-2222-222222222222",
                                              "quantity": 150.000,
                                              "unit": "KG",
                                              "haulId": "33333333-3333-3333-3333-333333333333",
                                              "caughtAt": "2026-04-15T05:15:00Z",
                                              "fishingAreaCode": "FAO-51",
                                              "latitude": 9.9312328,
                                              "longitude": 76.2673041
                                            }
                                          ]
                                        }
                                      ]
                                    }
                                    """
                    )
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Offline batch processed; inspect per-record SyncStatus (APPLIED, DUPLICATE, REJECTED)"),
            @ApiResponse(responseCode = "400", description = "Validation error in batch envelope or item constraints"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "409", description = "Conflict - clientTransactionId already used for a different trip")
    })
    @PostMapping("/offline-sync")
    public ResponseEntity<SyncResponse> synchronize(@Valid @RequestBody OfflineSyncRequest request) {
        return ResponseEntity.ok(catchService.synchronize(request));
    }

}