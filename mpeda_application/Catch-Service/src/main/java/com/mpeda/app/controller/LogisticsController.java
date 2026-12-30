package com.mpeda.app.controller;

import com.mpeda.app.dto.logistics.AssignTransportationRequest;
import com.mpeda.app.dto.logistics.CreateLogisticLotStatusRequest;
import com.mpeda.app.dto.logistics.LogisticLotStatusResponse;
import com.mpeda.app.dto.logistics.LogisticsResponse;
import com.mpeda.app.dto.logistics.UpdateLogisticLotStatusRequest;
import com.mpeda.app.enums.TransportationStatus;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.sevice.LogisticsService;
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
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/logistics")
@RequiredArgsConstructor
@Validated
@Tag(
        name = "Logistics Assignment",
        description = "Endpoints for assigning transportation to multi-selected catch lots"
)
public class LogisticsController {

    private final LogisticsService logisticsService;

    @Operation(
            summary = "Assign transportation to catch lots [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Creates a transportation assignment record in the `logistics` table for the selected catch `lots`.
                    Defaults `status` to `ASSIGNED` if omitted. When `status` is `CANCELED`, `remarks` is mandatory.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Transportation assignment payload",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = AssignTransportationRequest.class),
                    examples = @ExampleObject(
                            name = "Assign Transportation",
                            value = """
                                    {
                                      "exporterId": "11111111-1111-1111-1111-111111111111",
                                      "exporterName": "Oceanic Marine Exports Pvt Ltd",
                                      "mobileNumber": "9876543210",
                                      "vehicleId": "22222222-2222-2222-2222-222222222222",
                                      "registrationNumber": "KL-07-CD-4521",
                                      "vehicleDetails": "Refrigerated Insulated Truck",
                                      "plantId": "33333333-3333-3333-3333-333333333333",
                                      "plantAddress": "Plot 12, Willingdon Island, Kochi, Kerala 682003",
                                      "lots": [
                                        { "lotId": "LOT-20261209-301DA56D", "status": "IN_TRANSIT" },
                                        { "lotId": "LOT-20261209-0C4009BD", "status": "IN_TRANSIT" }
                                      ],
                                      "dateTime": "2026-12-23T10:30:00Z",
                                      "agentId": "44444444-4444-4444-4444-444444444444",
                                      "status": "ASSIGNED"
                                    }
                                    """
                    )
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Transportation assigned successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error or missing remarks for CANCELED status"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "409", description = "Conflict - Transportation is already assigned for one or more lots")
    })
    @PostMapping("/assign-transportation")
    public ResponseEntity<LogisticsResponse> assignTransportation(
            @Valid @RequestBody AssignTransportationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(logisticsService.assignTransportation(request));
    }

    @Operation(
            summary = "Record per-lot acceptance status [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Inserts one unique row per `lotId` into `logistic_lot_status` against the given `logisticId`
                    (fetching `exporterId` and `agentId` from `logistics`) and updates each lot's status in `logistics.lots`.
                    Returns `409 Conflict` if any `lotId` already exists anywhere in `logistic_lot_status`.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Per-lot status payload",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CreateLogisticLotStatusRequest.class),
                    examples = @ExampleObject(
                            name = "Exporter Accepts Lots",
                            value = """
                                    {
                                      "logisticId": "11111111-1111-1111-1111-111111111111",
                                      "lots": [
                                        {
                                          "lotId": "LOT-20261209-301DA56D",
                                          "acceptedQuantity": 250.500,
                                          "status": "EXPORTER_ACCEPTED"
                                        },
                                        {
                                          "lotId": "LOT-20261209-0C4009BD",
                                          "acceptedQuantity": 180.000,
                                          "status": "EXPORTER_ACCEPTED"
                                        }
                                      ]
                                    }
                                    """
                    )
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Lot status records created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error or lotId does not belong to logisticId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Logistics record not found"),
            @ApiResponse(responseCode = "409", description = "Conflict - Lot status already exists for one or more lot IDs")
    })
    @PostMapping("/lot-status")
    public ResponseEntity<List<LogisticLotStatusResponse>> createLotStatuses(
            @Valid @RequestBody CreateLogisticLotStatusRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(logisticsService.createLotStatuses(request));
    }

    @Operation(
            summary = "Update per-lot status by lotId [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Updates the `status` of an existing `logistic_lot_status` record by its `lotId`
                    (for example, from `EXPORTER_ACCEPTED` to `AGENT_ACCEPTED`), sets `approvedAt` when
                    transitioning to `AGENT_ACCEPTED`, and syncs the lot's status in `logistics.lots`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lot status updated successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error or invalid status"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Lot status record not found")
    })
    @PutMapping("/lot-status/{lotId}")
    public ResponseEntity<LogisticLotStatusResponse> updateLotStatus(
            @Parameter(
                    description = "Catch lot ID in logistic_lot_status",
                    required = true,
                    example = "LOT-20261209-301DA56D"
            )
            @PathVariable("lotId") String lotId,
            @Valid @RequestBody UpdateLogisticLotStatusRequest request) {
        return ResponseEntity.ok(logisticsService.updateLotStatus(lotId, request));
    }

    @Operation(
            summary = "Mark assigned transportation as received [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Updates the `logistics` record status from `ASSIGNED` to `RECEIVED` and records the `receivedAt` timestamp.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Logistics status updated to RECEIVED successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID or current status is not ASSIGNED"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Logistics record not found")
    })
    @PutMapping("/{logisticsId}/receive")
    public ResponseEntity<LogisticsResponse> markAsReceived(
            @Parameter(
                    description = "UUID of the logistics record",
                    required = true,
                    example = "11111111-1111-1111-1111-111111111111"
            )
            @PathVariable("logisticsId") UUID logisticsId) {
        return ResponseEntity.ok(logisticsService.markAsReceived(logisticsId));
    }

    @Operation(
            summary = "Fetch logistics records by exporterId with optional filters [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Fetches all records from the `logistics` table for the given `exporterId`,
                    with optional `agentId`, `status`, and `date` (YYYY-MM-DD, IST on `assignedAt`) filters.
                    Enriches each record with `agent` details and per-lot species data (`lotDetails`).
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Logistics records retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID, status, or date format"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "409", description = "Conflict - Transportation is already assigned for one or more lots")
    })
    @GetMapping("/exporter/{exporterId}")
    public ResponseEntity<List<LogisticsResponse>> getLogisticsByExporter(
            @Parameter(
                    description = "UUID of the exporter",
                    required = true,
                    example = "e2f82ea2-5a56-40df-9214-b6ddbfa32808"
            )
            @PathVariable("exporterId") UUID exporterId,
            @Parameter(
                    description = "Optional agent UUID filter",
                    example = "d304379b-1fb5-4dfa-80bb-28231b3692b4"
            )
            @RequestParam(value = "agentId", required = false) UUID agentId,
            @Parameter(
                    description = "Optional transportation status filter (ASSIGNED, RECEIVED, CANCELED)",
                    example = "ASSIGNED"
            )
            @RequestParam(value = "status", required = false) TransportationStatus status,
            @Parameter(
                    description = "Optional assignedAt date filter (YYYY-MM-DD, IST)",
                    example = "2026-12-29"
            )
            @RequestParam(value = "date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(logisticsService.getLogisticsByExporter(exporterId, agentId, status, date));
    }
}
