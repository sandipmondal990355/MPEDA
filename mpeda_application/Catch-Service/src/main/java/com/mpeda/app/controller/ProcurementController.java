package com.mpeda.app.controller;

import com.mpeda.app.dto.procurement.CreateProcurementRequest;
import com.mpeda.app.dto.procurement.ProcurementResponse;
import com.mpeda.app.dto.procurement.VesselTripProcurementsResponse;
import com.mpeda.app.enums.ProcurementStatus;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.sevice.ProcurementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/procurements")
@RequiredArgsConstructor
@Validated
@Tag(
        name = "Catch Procurement & Variance",
        description = "Endpoints for recording catch unloading weight variance and procurement reservations with 30-minute catch locking"
)
public class ProcurementController {

    private final ProcurementService procurementService;

    @Operation(
            summary = "Create catch procurement / weight variance [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Records actual weighed/procured quantity and weight variance (`actualWeight - estimatedWeightByCaptain`) for a catch record.
                    Defaults `status` to `RESERVED`, which locks the catch record for 30 minutes (`lockedUntil = now + 30m`) until the status becomes `CONFIRMED` or `CANCELLED` (or the 30-minute lock expires).
                    Concurrent procurement attempts for a catch with an active `RESERVED` lock fail with `409 Conflict`.

                    Intended stakeholder roles: `AGENT`, `EXPORTER`, `VESSEL_OPERATOR`, `MPEDA_OFFICER`.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Procurement and weight variance payload",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CreateProcurementRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Create Variance (RESERVED 30m Lock)",
                                    summary = "Record actual weight variance and lock catch for 30 minutes",
                                    value = """
                                            {
                                              "buyerId": "11111111-1111-1111-1111-111111111111",
                                              "sellerId": "22222222-2222-2222-2222-222222222222",
                                              "speciesId": "9026192c-c6ad-4164-a952-37ceede32032",
                                              "vesselId": "33333333-3333-3333-3333-333333333333",
                                              "tripId": "94db4b53-628e-4340-bcd4-c028b053daef",
                                              "catchId": "d68f25c6-db81-4c23-85c2-505021a25863",
                                              "estimatedWeightByCaptain": 1000.000,
                                              "actualWeight": 824.500,
                                              "availableQuantity": 175.500,
                                              "remarks": "Moisture / ice loss",
                                              "comment": "Weighed at harbour landing bay 2",
                                              "supportingEvidence": ["doc-001"],
                                              "status": "RESERVED"
                                            }
                                            """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Procurement variance created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error, catch/trip/species mismatch, or invalid status"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Catch record not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - Catch is locked by an active RESERVED procurement, in invalid status, or has no available quantity")
    })
    @PostMapping
    public ResponseEntity<ProcurementResponse> createProcurement(
            @Valid @RequestBody CreateProcurementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(procurementService.createProcurement(request));
    }

    @Operation(
            summary = "Get all procurements by vesselId and tripId [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves all procurement and weight variance records for a given `vesselId` and `tripId`, optionally filtered by `status` and/or `buyerId`.
                    Automatically releases any expired 30-minute `RESERVED` locks before returning results.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Vessel/trip procurement records retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID or status parameter"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping("/vessel/{vesselId}/trip/{tripId}")
    public ResponseEntity<VesselTripProcurementsResponse> getProcurementsByVesselAndTrip(
            @Parameter(
                    description = "UUID of the fishing vessel",
                    required = true,
                    example = "33333333-3333-3333-3333-333333333333"
            )
            @PathVariable("vesselId") UUID vesselId,
            @Parameter(
                    description = "UUID of the fishing trip",
                    required = true,
                    example = "94db4b53-628e-4340-bcd4-c028b053daef"
            )
            @PathVariable("tripId") UUID tripId,
            @Parameter(
                    description = "Optional filter by procurement status (RESERVED, CONFIRMED, CANCELLED)",
                    schema = @Schema(implementation = ProcurementStatus.class),
                    example = "RESERVED"
            )
            @RequestParam(value = "status", required = false) ProcurementStatus status,
            @Parameter(
                    description = "Optional filter by buyer UUID",
                    example = "11111111-1111-1111-1111-111111111111"
            )
            @RequestParam(value = "buyerId", required = false) UUID buyerId) {
        return ResponseEntity.ok(
                procurementService.getProcurementsByVesselAndTrip(vesselId, tripId, status, buyerId));
    }

    @Operation(
            summary = "Get procurement by tripId, vesselId, and procurementId [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves a single procurement and weight variance record matching `tripId`, `vesselId`, and `procurementId`.
                    Automatically releases the record if its 30-minute `RESERVED` lock has expired.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Procurement record retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format for tripId, vesselId, or procurementId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Procurement record not found for the given tripId, vesselId, and procurementId")
    })
    @GetMapping("/trip/{tripId}/vessel/{vesselId}/{procurementId}")
    public ResponseEntity<ProcurementResponse> getProcurementByTripVesselAndId(
            @Parameter(
                    description = "UUID of the fishing trip",
                    required = true,
                    example = "94db4b53-628e-4340-bcd4-c028b053daef"
            )
            @PathVariable("tripId") UUID tripId,
            @Parameter(
                    description = "UUID of the fishing vessel",
                    required = true,
                    example = "33333333-3333-3333-3333-333333333333"
            )
            @PathVariable("vesselId") UUID vesselId,
            @Parameter(
                    description = "UUID of the procurement record",
                    required = true,
                    example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
            )
            @PathVariable("procurementId") UUID procurementId) {
        return ResponseEntity.ok(
                procurementService.getProcurementByTripVesselAndId(tripId, vesselId, procurementId));
    }
}
