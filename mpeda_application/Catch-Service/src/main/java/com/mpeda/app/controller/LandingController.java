package com.mpeda.app.controller;

import com.mpeda.app.dto.CatchQuantityRequest;
import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.landing.CreateLandingRequest;
import com.mpeda.app.dto.landing.LandingItemResponse;
import com.mpeda.app.dto.landing.LandingResponse;
import com.mpeda.app.dto.landing.UpdateLandingRequest;
import com.mpeda.app.enums.LandingStatus;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.sevice.LandingService;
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
@RequestMapping("/api/v1/landings")
@RequiredArgsConstructor
@Validated
@Tag(
        name = "Landing Management",
        description = "Endpoints for creating, updating, searching, deleting landings and managing landed catch items"
)
public class LandingController {

    private final LandingService landingService;

    // 6. Create landing
    @Operation(
            summary = "Create a landing event [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Registers a new landing event for a trip at a landing centre in `OPEN` status.
                    Idempotent on `(tripId, landingCentreId, landedAt)`: re-submitting the exact same tuple returns the existing landing.
                    Only one `OPEN` landing can exist per `(tripId, landingCentreId)`. If GPS coordinates are supplied, both `latitude` and `longitude` must be provided together.

                    Intended stakeholder roles: `VESSEL_OPERATOR`, `AGENT`, `PROCESSING_UNIT`, `MPEDA_OFFICER`.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Landing creation payload",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CreateLandingRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Landing With GPS",
                                    summary = "Create landing with harbour GPS coordinates",
                                    value = """
                                            {
                                              "tripId": "11111111-1111-1111-1111-111111111111",
                                              "landingCentreId": "77777777-7777-7777-7777-777777777777",
                                              "landedAt": "2026-04-16T08:00:00Z",
                                              "latitude": 9.9390930,
                                              "longitude": 76.2602200
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Landing Without GPS",
                                    summary = "Create landing without optional GPS coordinates",
                                    value = """
                                            {
                                              "tripId": "11111111-1111-1111-1111-111111111111",
                                              "landingCentreId": "77777777-7777-7777-7777-777777777777",
                                              "landedAt": "2026-04-16T08:00:00Z"
                                            }
                                            """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Landing created (or idempotent replay returned)"),
            @ApiResponse(responseCode = "400", description = "Validation error or unpaired latitude/longitude"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "409", description = "Conflict - Trip already has an OPEN landing at this landing centre")
    })
    @PostMapping
    public ResponseEntity<LandingResponse> createLanding(@Valid @RequestBody CreateLandingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(landingService.createLanding(request));
    }

    // Search landings
    @Operation(
            summary = "Search landings [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves a paginated list of landing events sorted by `landedAt` descending, optionally filtered by `tripId`, `landingCentreId`, and `status`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Paginated landings retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid filter parameter or pagination bounds (page >= 0, 1 <= size <= 100)"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping
    public ResponseEntity<PageResponse<LandingResponse>> searchLandings(
            @Parameter(description = "Optional filter by fishing trip UUID", example = "11111111-1111-1111-1111-111111111111")
            @RequestParam(value = "tripId", required = false) UUID tripId,
            @Parameter(description = "Optional filter by landing centre UUID", example = "77777777-7777-7777-7777-777777777777")
            @RequestParam(value = "landingCentreId", required = false) UUID landingCentreId,
            @Parameter(
                    description = "Optional filter by landing status (OPEN, CLOSED, REJECTED)",
                    schema = @Schema(implementation = LandingStatus.class),
                    example = "OPEN"
            )
            @RequestParam(value = "status", required = false) LandingStatus status,
            @Parameter(description = "Zero-based page index (minimum 0, default 0)", example = "0")
            @RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1 to 100, default 20)", example = "20")
            @RequestParam(value = "size", defaultValue = "20") @Min(1) @Max(100) int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "landedAt"));
        return ResponseEntity.ok(landingService.searchLandings(tripId, landingCentreId, status, pageable));
    }

    // 8. Get landing
    @Operation(
            summary = "Get landing by ID [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves full details of a landing event including all attached landing items.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Landing retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format for landingId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Landing not found")
    })
    @GetMapping("/{landingId}")
    public ResponseEntity<LandingResponse> getLanding(
            @Parameter(
                    description = "UUID of the landing event",
                    required = true,
                    example = "99999999-9999-9999-9999-999999999999"
            )
            @PathVariable("landingId") UUID landingId) {
        return ResponseEntity.ok(landingService.getLanding(landingId));
    }

    // Update landing / change status
    @Operation(
            summary = "Update landing details or transition status [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Updates landing metadata (`landingCentreId`, `landedAt`, `latitude`, `longitude`) and/or transitions status.
                    At least one field must be provided. Metadata edits are allowed only while the landing is `OPEN` (and `latitude`/`longitude` must be paired).
                    Allowed status transitions: `OPEN -> CLOSED` (requires at least one landing item) or `OPEN -> REJECTED`.

                    Intended stakeholder roles: `AGENT`, `PROCESSING_UNIT`, `MPEDA_OFFICER`.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Landing update and/or status transition payload",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = UpdateLandingRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Update Landing Metadata",
                                    summary = "Update landedAt timestamp and harbour GPS while OPEN",
                                    value = """
                                            {
                                              "landedAt": "2026-04-16T09:15:00Z",
                                              "latitude": 9.9390930,
                                              "longitude": 76.2602200
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Close Landing",
                                    summary = "Transition OPEN landing to CLOSED",
                                    value = """
                                            {
                                              "status": "CLOSED"
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Reject Landing",
                                    summary = "Transition OPEN landing to REJECTED",
                                    value = """
                                            {
                                              "status": "REJECTED"
                                            }
                                            """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Landing updated successfully"),
            @ApiResponse(responseCode = "400", description = "Empty update payload, unpaired GPS coordinates, or invalid values"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Landing not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - Landing is not OPEN, invalid status transition, or closing with zero items")
    })
    @PutMapping("/{landingId}")
    public ResponseEntity<LandingResponse> updateLanding(
            @Parameter(
                    description = "UUID of the landing event",
                    required = true,
                    example = "99999999-9999-9999-9999-999999999999"
            )
            @PathVariable("landingId") UUID landingId,
            @Valid @RequestBody UpdateLandingRequest request) {
        return ResponseEntity.ok(landingService.updateLanding(landingId, request));
    }

    // Delete landing
    @Operation(
            summary = "Delete an OPEN landing [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Deletes a landing event and cascades deletion to its landing items.
                    Only `OPEN` landings with no associated lots can be deleted.

                    Intended stakeholder roles: `AGENT`, `PROCESSING_UNIT`, `MPEDA_OFFICER`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Landing deleted successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format for landingId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Landing not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - Landing is not OPEN or already has associated lots")
    })
    @DeleteMapping("/{landingId}")
    public ResponseEntity<Void> deleteLanding(
            @Parameter(
                    description = "UUID of the landing event to delete",
                    required = true,
                    example = "99999999-9999-9999-9999-999999999999"
            )
            @PathVariable("landingId") UUID landingId) {
        landingService.deleteLanding(landingId);
        return ResponseEntity.noContent().build();
    }

    // 7. Add landing item
    @Operation(
            summary = "Add a catch item to an OPEN landing [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Attaches a catch record quantity to an `OPEN` landing.
                    Rules: catch must belong to the same `tripId` as the landing, catch must be in `SUBMITTED` or `VALIDATED` status,
                    `unit` (defaults to `KG`) must match the catch unit, and landed quantity cannot exceed remaining unlanded catch quantity (excluding `REJECTED` landings).
                    Re-submitting the same `(landingId, catchId, quantity)` is idempotent.

                    Intended stakeholder roles: `VESSEL_OPERATOR`, `AGENT`, `PROCESSING_UNIT`, `MPEDA_OFFICER`.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Catch quantity payload to attach to the landing",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CatchQuantityRequest.class),
                    examples = @ExampleObject(
                            name = "Add Landed Catch Item",
                            summary = "Land 250.5 KG of a submitted catch",
                            value = """
                                    {
                                      "catchId": "55555555-5555-5555-5555-555555555555",
                                      "quantity": 250.500,
                                      "unit": "KG"
                                    }
                                    """
                    )
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Landing item added (or idempotent replay returned)"),
            @ApiResponse(responseCode = "400", description = "Validation error, catch belongs to different trip, or unit mismatch"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Landing or Catch not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - Landing not OPEN, catch not SUBMITTED/VALIDATED, duplicate catch with different quantity, or quantity exceeds remaining catch")
    })
    @PostMapping("/{landingId}/items")
    public ResponseEntity<LandingItemResponse> addItem(
            @Parameter(
                    description = "UUID of the target OPEN landing",
                    required = true,
                    example = "99999999-9999-9999-9999-999999999999"
            )
            @PathVariable("landingId") UUID landingId,
            @Valid @RequestBody CatchQuantityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(landingService.addItem(landingId, request));
    }

    // Remove landing item
    @Operation(
            summary = "Remove a catch item from an OPEN landing [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Removes a landing item from an `OPEN` landing, provided the catch item has not already been allocated to any lot.

                    Intended stakeholder roles: `AGENT`, `PROCESSING_UNIT`, `MPEDA_OFFICER`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Landing item removed successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format for landingId or itemId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Landing or landing item not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - Landing is not OPEN or item is already allocated to a lot")
    })
    @DeleteMapping("/{landingId}/items/{itemId}")
    public ResponseEntity<Void> deleteItem(
            @Parameter(
                    description = "UUID of the parent OPEN landing",
                    required = true,
                    example = "99999999-9999-9999-9999-999999999999"
            )
            @PathVariable("landingId") UUID landingId,
            @Parameter(
                    description = "UUID of the landing item to remove",
                    required = true,
                    example = "88888888-8888-8888-8888-888888888888"
            )
            @PathVariable("itemId") UUID itemId) {
        landingService.deleteItem(landingId, itemId);
        return ResponseEntity.noContent().build();
    }
}