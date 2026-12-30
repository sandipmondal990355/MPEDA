package com.mpeda.app.controller;

import com.mpeda.app.dto.procurement.AgentDailyLotsResponse;
import com.mpeda.app.dto.procurement.CancelProcurementRequest;
import com.mpeda.app.dto.procurement.CancelProcurementResponse;
import com.mpeda.app.dto.procurement.CatchLotsSummaryResponse;
import com.mpeda.app.dto.procurement.CreateProcurementRequest;
import com.mpeda.app.dto.procurement.ExporterDailyLotsResponse;
import com.mpeda.app.dto.procurement.ExporterSegregatedLotsResponse;
import com.mpeda.app.dto.procurement.LotDetailsResponse;
import com.mpeda.app.dto.procurement.ProcurementCancellationResponse;
import com.mpeda.app.dto.procurement.ProcurementResponse;
import com.mpeda.app.dto.procurement.VesselTripProcurementsResponse;
import com.mpeda.app.enums.ProcurementStatus;
import com.mpeda.app.exception.BadRequestException;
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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/procurements")
@RequiredArgsConstructor
@Validated
@Tag(
        name = "Catch Procurement & Variance",
        description = "Endpoints for recording catch unloading weight variance, role-based 30-minute reservation locking, confirmation, cancellation rollback, and procurement queries"
)
public class ProcurementController {

    private final ProcurementService procurementService;

    @Operation(
            summary = "Create catch procurement / weight variance [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Records actual weighed/procured quantity and weight variance (`actualWeight - estimatedWeightByCaptain`) for a catch record.
                    When reserving (default), resolves the status dynamically from the JWT `role` claim (e.g., `AGENT` -> `AGENT_RESERVED`, `EXPORTER` -> `EXPORTER_RESERVED`),
                    and locks the catch record for 30 minutes (`lockedUntil = now + 30m`).
                    When confirming (`CONFIRMED` / `*_CONFIRMED`), resolves to `<ROLE>_CONFIRMED` (e.g., `AGENT_CONFIRMED`) with no lock (`locked = false`, `lockedAt = null`, `lockedUntil = null`).
                    Expired locks are rolled back, removed from `procurement`, and archived in `procurement_cancellations`.
                    Concurrent procurement attempts for a catch with an active `*_RESERVED` lock fail with `409 Conflict`.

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
                                    name = "Create Variance (Role-based 30m Lock)",
                                    summary = "Record actual weight variance and lock catch for 30 minutes",
                                    value = """
                                            {
                                              "buyerId": "11111111-1111-1111-1111-111111111111",
                                              "sellerId": "22222222-2222-2222-2222-222222222222",
                                              "captainId": "44444444-4444-4444-4444-444444444444",
                                              "speciesId": "9026192c-c6ad-4164-a952-37ceede32032",
                                              "vesselId": "33333333-3333-3333-3333-333333333333",
                                              "tripId": "94db4b53-628e-4340-bcd4-c028b053daef",
                                              "catchId": "d68f25c6-db81-4c23-85c2-505021a25863",
                                              "estimatedWeightByCaptain": 1000.000,
                                              "actualWeight": 824.500,
                                              "availableQuantity": 175.500,
                                              "reasons": ["Moisture / ice loss", "Sorting trim"],
                                              "comment": "Weighed at harbour landing bay 2",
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
            @ApiResponse(responseCode = "409", description = "Conflict - Catch is locked by an active *_RESERVED procurement, in invalid status, or has no available quantity")
    })
    @PostMapping
    public ResponseEntity<ProcurementResponse> createProcurement(
            @Valid @RequestBody CreateProcurementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(procurementService.createProcurement(request));
    }

    @Operation(
            summary = "Confirm one or more reserved/pending-approval procurements and remove locks [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Confirms one or more active reserved or pending-approval procurements (`*_RESERVED`, `RESERVED`, `*_PENDING_APPROVAL`, `PENDING_APPROVAL`) passed via the `procurementIds` query parameter (1 to 50).
                    Maintains `VESSEL_OPERATOR_CONFIRMED` when both `sellerId` and `captainId` are present on the procurement record (regardless of whether confirmed by captain, vessel owner, or vessel operator),
                    or `AGENT_CONFIRMED` when `captainId` is not present. Records `approvedBy` from the authenticated JWT token (`id` claim), and removes the 30-minute lock (`locked = false`, `lockedAt = null`, `lockedUntil = null`).
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Procurements confirmed and locks removed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed - procurementIds must contain 1 to 50 valid UUIDs"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "One or more procurementId values not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - One or more procurements are already confirmed, already cancelled, or expired")
    })
    @PostMapping("/confirm")
    public ResponseEntity<List<ProcurementResponse>> confirmProcurements(
            @Parameter(
                    description = "One or more procurement UUIDs to confirm",
                    required = true,
                    example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
            )
            @RequestParam("procurementIds")
            @NotEmpty(message = "At least one procurementId is required")
            @Size(min = 1, max = 50)
            List<@NotNull(message = "procurementId must not be null") UUID> procurementIds) {
        return ResponseEntity.ok(procurementService.confirmProcurements(procurementIds));
    }

    @Operation(
            summary = "Submit procurements for seller/captain pending approval & send email [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Transitions one or more procurements (1 to 50 `procurementIds`) to `VESSEL_OPERATOR_PENDING_APPROVAL`
                    when both `sellerId` and `captainId` are present on the procurement record, or `AGENT_PENDING_APPROVAL` when `captainId` is not present,
                    clears any reservation lock, and sends an email notification with the enriched lot details (`/api/v1/procurements/lot/{lotId}` payload)
                    to the `sellerId` email address and—if `captainId` is present on that procurement record in the `procurement` table—to the captain's email address as well.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Procurements moved to *_PENDING_APPROVAL and email notifications triggered"),
            @ApiResponse(responseCode = "400", description = "Validation failed - procurementIds must contain 1 to 50 valid UUIDs"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "One or more procurementId values not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - One or more procurements are already pending approval, already cancelled, or expired")
    })
    @PostMapping("/pending-approval")
    public ResponseEntity<List<ProcurementResponse>> sendForPendingApproval(
            @Parameter(
                    description = "One or more procurement UUIDs to mark as *_PENDING_APPROVAL",
                    required = true,
                    example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
            )
            @RequestParam("procurementIds")
            @NotEmpty(message = "At least one procurementId is required")
            @Size(min = 1, max = 50)
            List<@NotNull(message = "procurementId must not be null") UUID> procurementIds) {
        return ResponseEntity.ok(procurementService.sendForPendingApproval(procurementIds));
    }

    @Operation(
            summary = "Get all procurements pending approval [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves all procurement records in `PENDING_APPROVAL` or any `*_PENDING_APPROVAL` status
                    (such as `VESSEL_OPERATOR_PENDING_APPROVAL` or `AGENT_PENDING_APPROVAL`),
                    with optional filters for exact `status`, `sellerId`, `captainId`, `buyerId`, `vesselId`, and `tripId`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Pending approval procurement records retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid status or UUID parameter"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping("/pending-approval")
    public ResponseEntity<List<ProcurementResponse>> getAllPendingApprovals(
            @Parameter(
                    description = "Optional filter by pending approval status (e.g., VESSEL_OPERATOR_PENDING_APPROVAL, AGENT_PENDING_APPROVAL)",
                    schema = @Schema(implementation = ProcurementStatus.class),
                    example = "VESSEL_OPERATOR_PENDING_APPROVAL"
            )
            @RequestParam(value = "status", required = false) String status,
            @Parameter(description = "Optional filter by seller UUID")
            @RequestParam(value = "sellerId", required = false) UUID sellerId,
            @Parameter(description = "Optional filter by captain UUID")
            @RequestParam(value = "captainId", required = false) UUID captainId,
            @Parameter(description = "Optional filter by buyer UUID")
            @RequestParam(value = "buyerId", required = false) UUID buyerId,
            @Parameter(description = "Optional filter by vessel UUID")
            @RequestParam(value = "vesselId", required = false) UUID vesselId,
            @Parameter(description = "Optional filter by trip UUID")
            @RequestParam(value = "tripId", required = false) UUID tripId) {
        if (captainId == null) {
            return ResponseEntity.ok(
                    procurementService.getAllPendingApprovals(status, sellerId, buyerId, vesselId, tripId));
        }
        return ResponseEntity.ok(
                procurementService.getAllPendingApprovals(status, sellerId, captainId, buyerId, vesselId, tripId));
    }

    @Operation(
            summary = "Get all procurements by vesselId and tripId [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves all active/confirmed procurement and weight variance records for a given `vesselId` and `tripId`, optionally filtered by `status` and/or `buyerId`.
                    Passing `status=RESERVED` matches all `*_RESERVED` statuses, `status=CONFIRMED` matches all `*_CONFIRMED` statuses, or pass a specific status like `AGENT_RESERVED` or `AGENT_CONFIRMED`.
                    Automatically rolls back and archives any expired 30-minute reserved locks before returning results.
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
                    description = "Optional filter by procurement status (e.g., RESERVED, AGENT_RESERVED, CONFIRMED, AGENT_CONFIRMED)",
                    schema = @Schema(implementation = ProcurementStatus.class),
                    example = "AGENT_RESERVED"
            )
            @RequestParam(value = "status", required = false) String status,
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
                    If its 30-minute reserved lock has expired, archives the cancellation in `procurement_cancellations`, removes the row from `procurement`, and returns the rolled-back state.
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

    @Operation(
            summary = "Cancel a reserved procurement and roll back weights [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Cancels an active reserved procurement (`*_RESERVED` or `RESERVED`), records `(procurementId, captainId, canceledBy, status=CANCELLED, cancelledReason, reasons)`
                    in `procurement_cancellations` (`canceledBy` is resolved from the authenticated JWT token `id` claim), deletes the reservation from `procurement`, and returns the rolled-back weights (`actualWeight`, `variance`, `availableQuantity`).
                    Confirmed procurements (`CONFIRMED` / `*_CONFIRMED`) cannot be cancelled.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Procurement cancelled and weights rolled back successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error or invalid procurementId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Procurement record not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - Procurement is already confirmed or already cancelled")
    })
    @PostMapping("/{procurementId}/cancel")
    public ResponseEntity<CancelProcurementResponse> cancelProcurement(
            @Parameter(
                    description = "UUID of the reserved procurement to cancel",
                    required = true,
                    example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
            )
            @PathVariable("procurementId") UUID procurementId,
            @Valid @RequestBody CancelProcurementRequest request) {
        return ResponseEntity.ok(procurementService.cancelProcurement(procurementId, request));
    }

    @Operation(
            summary = "Cancel one or more procurements with mandatory cancellation reason [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Cancels one or more non-confirmed procurements (1 to 50 `procurementIds`) with a mandatory `cancelledReason` text field stored in `procurement_cancellations.cancelled_reason`.
                    Records `canceledBy` from the authenticated JWT token (`id` claim), removes the rows from `procurement`, and returns the rolled-back weights (`actualWeight`, `variance`, `availableQuantity`).
                    Expired 30-minute reservation locks are automatically archived with `cancelledReason = "Cancelled due to 30 minutes lock"`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Procurements cancelled and archived successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed - procurementIds and cancelledReason are required"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "One or more procurementId values not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - One or more procurements are already confirmed or already cancelled")
    })
    @PostMapping("/cancellations")
    public ResponseEntity<List<CancelProcurementResponse>> cancelProcurements(
            @Parameter(
                    description = "One or more procurement UUIDs to cancel",
                    required = true,
                    example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
            )
            @RequestParam("procurementIds")
            @NotEmpty(message = "At least one procurementId is required")
            @Size(min = 1, max = 50)
            List<@NotNull(message = "procurementId must not be null") UUID> procurementIds,
            @Parameter(
                    description = "Mandatory reason for cancellation (stored in procurement_cancellations.cancelled_reason)",
                    required = true,
                    example = "Buyer cancelled reservation"
            )
            @RequestParam("cancelledReason")
            @NotBlank(message = "cancelledReason is required")
            @Size(max = 1000, message = "cancelledReason must not exceed 1000 characters")
            String cancelledReason) {
        if (cancelledReason == null || cancelledReason.isBlank()) {
            throw new BadRequestException("cancelledReason is required");
        }
        return ResponseEntity.ok(procurementService.cancelProcurements(procurementIds, cancelledReason));
    }

    @Operation(
            summary = "Get cancelled procurement records [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves archived cancellation records from `procurement_cancellations`, optionally filtered by `procurementId`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Cancellation records retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid procurementId UUID"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping("/cancellations")
    public ResponseEntity<List<ProcurementCancellationResponse>> getCancellations(
            @Parameter(
                    description = "Optional filter by cancelled procurement UUID",
                    example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
            )
            @RequestParam(value = "procurementId", required = false) UUID procurementId) {
        return ResponseEntity.ok(procurementService.getCancellations(procurementId));
    }

    @Operation(
            summary = "Generate species-wise lotIds for vessel, trip, buyer, seller & species [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Generates a unique `lotId` (format `LOT-YYYYMMDD-XXXXXXXX`) per species for procurement records matching `vesselId`, `tripId`, `buyerId` (agentId), `sellerId`, and `speciesIds`.
                    All five fields (`vesselId`, `tripId`, `buyerId`, `sellerId`, `speciesIds`) are mandatory.
                    Only sets `lotId` without modifying procurement status or reservation locks.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lot IDs generated successfully"),
            @ApiResponse(responseCode = "400", description = "Missing or invalid vesselId, tripId, buyerId, sellerId, or speciesIds"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "No procurement records found for the given vesselId, tripId, buyerId, sellerId, and speciesIds")
    })
    @PostMapping("/vessel/{vesselId}/trip/{tripId}/generate-lots")
    public ResponseEntity<VesselTripProcurementsResponse> generateLotsForVesselAndTrip(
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
                    description = "UUID of the buyer (agentId)",
                    required = true,
                    example = "11111111-1111-1111-1111-111111111111"
            )
            @RequestParam("buyerId") UUID buyerId,
            @Parameter(
                    description = "UUID of the seller (vessel operator / captain)",
                    required = true,
                    example = "22222222-2222-2222-2222-222222222222"
            )
            @RequestParam("sellerId") UUID sellerId,
            @Parameter(
                    description = "One or more species UUIDs to generate lots for",
                    required = true,
                    example = "9026192c-c6ad-4164-a952-37ceede32032"
            )
            @RequestParam("speciesIds") @jakarta.validation.constraints.NotEmpty(message = "At least one speciesId is required") List<UUID> speciesIds) {
        return ResponseEntity.ok(procurementService.generateLotsForVesselAndTrip(vesselId, tripId, buyerId, sellerId, speciesIds));
    }

    @Operation(
            summary = "Fetch generated catch lots by vesselId, tripId & buyerId [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Fetches all generated catch lots (`lotId` present) for the given `vesselId`, `tripId`, and `buyerId`,
                    enriched with full details for `vessel`, `trip`, `buyer`, `seller`, `speciesName`, and `catchRecord` for the Select Catch LOT's screen.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Catch lots retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format for vesselId, tripId, or buyerId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping("/vessel/{vesselId}/trip/{tripId}/buyer/{buyerId}/lots")
    public ResponseEntity<CatchLotsSummaryResponse> getLotsByVesselTripAndBuyer(
            @Parameter(
                    description = "UUID of the fishing vessel",
                    required = true,
                    example = "5cf8918a-a6dc-4a8d-872a-df9f8fea9cf8"
            )
            @PathVariable("vesselId") UUID vesselId,
            @Parameter(
                    description = "UUID of the fishing trip",
                    required = true,
                    example = "07a54759-20de-4eae-a971-0da374885bca"
            )
            @PathVariable("tripId") UUID tripId,
            @Parameter(
                    description = "UUID of the buyer (agentId)",
                    required = true,
                    example = "683f4bff-18e4-4ca0-920b-5bf3250df29c"
            )
            @PathVariable("buyerId") UUID buyerId) {
        return ResponseEntity.ok(procurementService.getLotsByVesselTripAndBuyer(vesselId, tripId, buyerId));
    }

    @Operation(
            summary = "Fetch all non-cancelled lots for today by agentId [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Fetches all generated catch lots (`lotId` present) created today (or on optional `date` `YYYY-MM-DD`, IST) for the given `agentId` (`buyerId`),
                    excluding any records with `CANCELLED` status. Enriches `agent`, `vessel`, `trip`, `seller`, `speciesName`, and `catchRecord` against all IDs.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Today's agent catch lots retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format for agentId or invalid date format"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping("/agent/{agentId}/lots/today")
    public ResponseEntity<AgentDailyLotsResponse> getTodayLotsByAgent(
            @Parameter(
                    description = "UUID of the agent (buyerId)",
                    required = true,
                    example = "11111111-1111-1111-1111-111111111111"
            )
            @PathVariable("agentId") UUID agentId,
            @Parameter(
                    description = "Optional date filter (YYYY-MM-DD, defaults to today in IST)",
                    example = "2026-12-09"
            )
            @RequestParam(value = "date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(procurementService.getTodayLotsByAgent(agentId, date));
    }

    @Operation(
            summary = "Fetch lot records for an Agent under a linked Exporter [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Verifies in `Identity-Service.exporter_agents` that `exporterId` is actively linked to `agentId`.
                    If linked, returns all non-cancelled lots (or filtered to optional `date` `YYYY-MM-DD`, IST),
                    including both procurement `status` (e.g. `VESSEL_OPERATOR_CONFIRMED`) and latest `transportationStatus` from `logistics` (e.g. `ASSIGNED`, `RECEIVED`, `CANCELED`, or `NOT_ASSIGNED`).
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Exporter-agent catch lots retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Exporter is not linked with Agent or invalid UUID/date format"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping("/exporter/{exporterId}/agent/{agentId}/lots/records")
    public ResponseEntity<AgentDailyLotsResponse> getTodayLotsByExporterAndAgent(
            @Parameter(
                    description = "UUID of the exporter",
                    required = true,
                    example = "e2f82ea2-5a56-40df-9214-b6ddbfa32808"
            )
            @PathVariable("exporterId") UUID exporterId,
            @Parameter(
                    description = "UUID of the agent (buyerId)",
                    required = true,
                    example = "7857d8f5-861e-492e-a065-55360c5c6263"
            )
            @PathVariable("agentId") UUID agentId,
            @Parameter(
                    description = "Optional date filter (YYYY-MM-DD, IST). If omitted, fetches all records.",
                    example = "2026-12-23"
            )
            @RequestParam(value = "date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(procurementService.getTodayLotsByExporterAndAgent(exporterId, agentId, date));
    }

    @Operation(
            summary = "Fetch lot records for ALL Agents under an Exporter [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Fetches all active Agents mapped under `exporterId` in `Identity-Service.exporter_agents`,
                    then queries `procurement` for all non-cancelled lots across those Agents (or filtered to optional `date` `YYYY-MM-DD`, IST),
                    and resolves the latest `transportationStatus` from `logistics` (`ASSIGNED`, `RECEIVED`, `CANCELED`, or `NOT_ASSIGNED`) for each `lotId`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Exporter catch lots retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID/date format"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping("/exporter/{exporterId}/lots/records")
    public ResponseEntity<ExporterDailyLotsResponse> getTodayLotsByExporter(
            @Parameter(
                    description = "UUID of the exporter",
                    required = true,
                    example = "e2f82ea2-5a56-40df-9214-b6ddbfa32808"
            )
            @PathVariable("exporterId") UUID exporterId,
            @Parameter(
                    description = "Optional date filter (YYYY-MM-DD, IST). If omitted, fetches all records.",
                    example = "2026-12-24"
            )
            @RequestParam(value = "date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(procurementService.getTodayLotsByExporter(exporterId, date));
    }

    @Operation(
            summary = "Fetch segregated procurement & logistic lot records for ALL Agents under an Exporter [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Fetches all active Agents mapped under `exporterId` in `Identity-Service.exporter_agents`,
                    queries `procurement` for all non-cancelled lots across those Agents (or filtered to optional `date` `YYYY-MM-DD`, IST),
                    and segregates them into two lists: `procurement` (lots not yet in `logistics`, with procurement `status`)
                    and `logistic` (lots present in `logistics`, with `transportationStatus`).
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Segregated exporter catch lots retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID/date format"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping("/exporter/{exporterId}/lots/segregated")
    public ResponseEntity<ExporterSegregatedLotsResponse> getSegregatedLotsByExporter(
            @Parameter(
                    description = "UUID of the exporter",
                    required = true,
                    example = "e2f82ea2-5a56-40df-9214-b6ddbfa32808"
            )
            @PathVariable("exporterId") UUID exporterId,
            @Parameter(
                    description = "Optional date filter (YYYY-MM-DD, IST). If omitted, fetches all records.",
                    example = "2026-12-15"
            )
            @RequestParam(value = "date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(procurementService.getSegregatedLotsByExporter(exporterId, date));
    }

    @Operation(
            summary = "Get procurement lot details by lotId [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Looks up procurement record(s) by `lotId` in the `procurement` table and enriches the response with full cross-service details:
                    - Vessel (`vesselName` and full `vessel` details from `masterdata_db.vessels` & `harbours`)
                    - Trip (`tripNo` and full `trip` details from `vessel_trip.trips` & `harbours`)
                    - Buyer (`buyer` details from `Identity-Service.users`)
                    - Seller (`seller` details from `Identity-Service.users`)
                    - Species (`speciesName` and full `species` details from `masterdata_db.species`)
                    - Catch records (`catchRecord` details from `catch_records`)
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lot details retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Blank or invalid lotId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "No procurement records found for the given lotId")
    })
    @GetMapping("/lot/{lotId}")
    public ResponseEntity<LotDetailsResponse> getByLotId(
            @Parameter(
                    description = "Generated procurement lot identifier",
                    required = true,
                    example = "LOT-20261208-A1B2C3D4"
            )
            @PathVariable("lotId") @NotBlank(message = "lotId is required") String lotId) {
        return ResponseEntity.ok(procurementService.getByLotId(lotId));
    }
}
