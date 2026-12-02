package com.mpeda.app.controller;

import com.mpeda.app.dto.*;
import com.mpeda.app.entity.ShipmentStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.LogisticsEventService;
import com.mpeda.app.service.PlantReceiptService;
import com.mpeda.app.service.ShipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/shipments")
@Tag(
        name = "Shipments",
        description = "Endpoints for managing seafood traceability shipments through their full lifecycle: Create -> Assign Vehicle -> Add Items -> Dispatch -> Arrive -> Plant Receipt & Audit Events"
)
public class ShipmentController {

    private static final int MAX_PAGE_SIZE = 100;

    private final ShipmentService shipmentService;
    private final PlantReceiptService receiptService;
    private final LogisticsEventService eventService;

    public ShipmentController(ShipmentService shipmentService, PlantReceiptService receiptService,
                              LogisticsEventService eventService) {
        this.shipmentService = shipmentService;
        this.receiptService = receiptService;
        this.eventService = eventService;
    }

    @Operation(
            summary = "Create a new shipment [🔒 VEHICLE_WRITE]",
            description = SecurityRoles.SWAGGER_VEHICLE_WRITE
                    + "Creates a new shipment in `CREATED` status with an auto-generated `shipmentNo` (`SHP-YYYYMMDD-NNNNNN`) and records a `SHIPMENT_CREATED` audit event. "
                    + "Rejects duplicate active shipments (`CREATED`, `DISPATCHED`, `IN_TRANSIT`, `ARRIVED`) with the same `sourceLocationId`, `destinationPlantId`, and `plannedAt`."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Shipment creation payload (* indicates mandatory fields)",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CreateShipmentRequest.class),
                    examples = @ExampleObject(
                            name = "Create Shipment",
                            summary = "Standard shipment creation request",
                            value = """
                                    {
                                      "sourceLocationId": "11111111-1111-1111-1111-111111111111",
                                      "destinationPlantId": "22222222-2222-2222-2222-222222222222",
                                      "plannedAt": "2026-05-01T08:30:00Z"
                                    }
                                    """
                    )
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Shipment created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed or malformed request body",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Full authentication is required",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Access denied: insufficient role privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "An active shipment already exists for this source, plant, and planned time",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentResponse create(@Valid @RequestBody CreateShipmentRequest request) {
        return shipmentService.create(request);
    }

    @Operation(
            summary = "Search shipments [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER
                    + "Returns a paginated list of shipments ordered by `plannedAt` descending, `createdAt` descending, and `id` ascending. "
                    + "Note: `vehicle` and `items` fields are omitted in search results; use `GET /api/v1/shipments/{id}` for full details."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Shipments retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid query parameter (e.g., dateFrom > dateTo, invalid paging bounds, or invalid status/UUID/date format)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Full authentication is required",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Access denied: insufficient role privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    public PageResponse<ShipmentResponse> search(
            @Parameter(description = "Filter by shipment lifecycle status (`CREATED`, `DISPATCHED`, `IN_TRANSIT`, `ARRIVED`, `RECEIVED`, `CANCELLED`)",
                    example = "CREATED")
            @RequestParam(required = false) ShipmentStatus status,
            @Parameter(description = "Filter by destination processing plant UUID",
                    example = "22222222-2222-2222-2222-222222222222")
            @RequestParam(required = false) UUID plantId,
            @Parameter(description = "Inclusive start date (UTC calendar day on `plannedAt`) in ISO `YYYY-MM-DD` format",
                    example = "2026-05-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @Parameter(description = "Inclusive end date (UTC calendar day on `plannedAt`) in ISO `YYYY-MM-DD` format",
                    example = "2026-05-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @Parameter(description = "Zero-based page index (>= 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (1 to 100)", example = "20")
            @RequestParam(defaultValue = "20") int size) {
        checkPaging(page, size);
        return shipmentService.search(status, plantId, dateFrom, dateTo, page, size);
    }

    @Operation(
            summary = "Get shipment by ID [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER
                    + "Retrieves full details of a single shipment, including the latest assigned `vehicle` (if any) and all loaded `items`."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Shipment found and returned"),
            @ApiResponse(responseCode = "400", description = "Invalid shipment UUID format",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Full authentication is required",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Access denied: insufficient role privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Shipment not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    public ShipmentResponse get(
            @Parameter(description = "UUID of the shipment", required = true, example = "55555555-5555-5555-5555-555555555555")
            @PathVariable UUID id) {
        return shipmentService.get(id);
    }

    @Operation(
            summary = "Assign vehicle to shipment [🔒 VEHICLE_WRITE]",
            description = SecurityRoles.SWAGGER_VEHICLE_WRITE
                    + "Assigns a transport vehicle (and optional driver details) to a shipment. Shipment must currently be in `CREATED` status. Records a `VEHICLE_ASSIGNED` audit event."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Vehicle assignment payload (* indicates mandatory fields)",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = AssignVehicleRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "With Driver Details",
                                    summary = "Vehicle ID with driver name and mobile",
                                    value = """
                                            {
                                              "vehicleId": "33333333-3333-3333-3333-333333333333",
                                              "driverName": "Rajan Nair",
                                              "driverMobile": "+919876543210"
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Vehicle ID Only",
                                    summary = "Minimal payload with only mandatory vehicleId",
                                    value = """
                                            {
                                              "vehicleId": "33333333-3333-3333-3333-333333333333"
                                            }
                                            """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Vehicle assigned successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed or shipment is not in CREATED status",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Full authentication is required",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Access denied: insufficient role privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Shipment not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping("/{id}/vehicle")
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentVehicleResponse assignVehicle(
            @Parameter(description = "UUID of the shipment", required = true, example = "55555555-5555-5555-5555-555555555555")
            @PathVariable UUID id,
            @Valid @RequestBody AssignVehicleRequest request) {
        return shipmentService.assignVehicle(id, request);
    }

    @Operation(
            summary = "Add lot item to shipment [🔒 VEHICLE_WRITE]",
            description = SecurityRoles.SWAGGER_VEHICLE_WRITE
                    + "Adds a traceability lot line item to a shipment. Shipment must currently be in `CREATED` status, and each `lotId` may only be added once per shipment. "
                    + "If `unit` is omitted or blank, it defaults to `KG`. Records an `ITEM_ADDED` audit event."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Shipment lot item payload (* indicates mandatory fields)",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = AddShipmentItemRequest.class),
                    examples = @ExampleObject(
                            name = "Add Lot Item",
                            summary = "Add a lot with quantity and unit",
                            value = """
                                    {
                                      "lotId": "44444444-4444-4444-4444-444444444444",
                                      "quantity": 250.500,
                                      "unit": "KG"
                                    }
                                    """
                    )
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Lot item added to shipment successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed or malformed request body",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Full authentication is required",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Access denied: insufficient role privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Shipment not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Shipment is not in CREATED status or lot is already on this shipment",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping("/{id}/items")
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentItemResponse addItem(
            @Parameter(description = "UUID of the shipment", required = true, example = "55555555-5555-5555-5555-555555555555")
            @PathVariable UUID id,
            @Valid @RequestBody AddShipmentItemRequest request) {
        return shipmentService.addItem(id, request);
    }

    @Operation(
            summary = "Dispatch shipment [🔒 VEHICLE_WRITE]",
            description = SecurityRoles.SWAGGER_VEHICLE_WRITE
                    + "Transitions a `CREATED` shipment to `DISPATCHED` and records a `DISPATCHED` audit event. "
                    + "Preconditions: at least one vehicle must be assigned and at least one lot item must be added. "
                    + "The request body is optional; if omitted, `dispatchedAt` defaults to current server time. If GPS coordinates are supplied, both `latitude` and `longitude` must be provided together."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Optional dispatch timestamp and GPS coordinates (entire body may be omitted)",
            required = false,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = DispatchRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "With Timestamp and GPS",
                                    summary = "Explicit dispatch time and coordinates",
                                    value = """
                                            {
                                              "dispatchedAt": "2026-05-01T09:15:00Z",
                                              "latitude": 9.9312328,
                                              "longitude": 76.2673041
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Minimal Empty Payload",
                                    summary = "Defaults dispatchedAt to current server time without GPS",
                                    value = "{}"
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Shipment dispatched successfully"),
            @ApiResponse(responseCode = "400", description = "Missing vehicle or items before dispatch, invalid coordinates, or latitude/longitude not provided together",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Full authentication is required",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Access denied: insufficient role privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Shipment not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Shipment cannot be dispatched from its current status",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping("/{id}/dispatch")
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    public ShipmentResponse dispatch(
            @Parameter(description = "UUID of the shipment", required = true, example = "55555555-5555-5555-5555-555555555555")
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) DispatchRequest request) {
        return shipmentService.dispatch(id, request != null ? request : new DispatchRequest(null, null, null));
    }

    @Operation(
            summary = "Record shipment arrival [🔒 VEHICLE_WRITE]",
            description = SecurityRoles.SWAGGER_VEHICLE_WRITE
                    + "Transitions a `DISPATCHED` or `IN_TRANSIT` shipment to `ARRIVED` and records an `ARRIVED` audit event. "
                    + "The request body is optional; if omitted, `arrivedAt` defaults to current server time (and must not be before `dispatchedAt`). "
                    + "If GPS coordinates are supplied, both `latitude` and `longitude` must be provided together."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Optional arrival timestamp and GPS coordinates (entire body may be omitted)",
            required = false,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ArriveRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "With Timestamp and GPS",
                                    summary = "Explicit arrival time and plant gate coordinates",
                                    value = """
                                            {
                                              "arrivedAt": "2026-05-01T14:45:00Z",
                                              "latitude": 9.9674120,
                                              "longitude": 76.2451090
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Minimal Empty Payload",
                                    summary = "Defaults arrivedAt to current server time without GPS",
                                    value = "{}"
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Shipment arrival recorded successfully"),
            @ApiResponse(responseCode = "400", description = "arrivedAt is before dispatchedAt, invalid coordinates, or latitude/longitude not provided together",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Full authentication is required",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Access denied: insufficient role privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Shipment not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Arrival can only be recorded for a DISPATCHED or IN_TRANSIT shipment",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping("/{id}/arrive")
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    public ShipmentResponse arrive(
            @Parameter(description = "UUID of the shipment", required = true, example = "55555555-5555-5555-5555-555555555555")
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) ArriveRequest request) {
        return shipmentService.arrive(id, request != null ? request : new ArriveRequest(null, null, null));
    }

    @Operation(
            summary = "Record plant receipt for shipment [🔒 PLANT_WRITE]",
            description = SecurityRoles.SWAGGER_PLANT_WRITE
                    + "Records a processing plant receipt for an `ARRIVED` shipment, transitions the shipment status to `RECEIVED`, and appends a `PLANT_RECEIVED` audit event. "
                    + "`receivedAt` must not be before `arrivedAt`. When `items` is provided, every `lotId` must belong to the shipment (with no duplicates) and item quantities must sum to `receivedQuantity`."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Plant receipt payload (* indicates mandatory fields)",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = PlantReceiptRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "With Per-Lot Item Breakdown",
                                    summary = "Plant receipt including itemized per-lot quantities",
                                    value = """
                                            {
                                              "receivedAt": "2026-05-01T15:30:00Z",
                                              "receivedQuantity": 248.750,
                                              "unit": "KG",
                                              "remarks": "Ice intact; minor moisture loss of 1.75 kg",
                                              "items": [
                                                {
                                                  "lotId": "44444444-4444-4444-4444-444444444444",
                                                  "receivedQuantity": 248.750
                                                }
                                              ]
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Total Quantity Only",
                                    summary = "Plant receipt without per-lot item breakdown",
                                    value = """
                                            {
                                              "receivedAt": "2026-05-01T15:30:00Z",
                                              "receivedQuantity": 248.750,
                                              "unit": "KG",
                                              "remarks": "Accepted at receiving bay"
                                            }
                                            """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Plant receipt recorded successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed, receivedAt before arrivedAt, invalid lot breakdown, or item sum mismatch",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Full authentication is required",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Access denied: insufficient role privileges (requires MPEDA_OFFICER or PROCESSING_UNIT)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Shipment not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Plant receipt already recorded or shipment is not in ARRIVED status",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping("/{id}/plant-receipt")
    @PreAuthorize(SecurityRoles.HAS_PLANT_WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public PlantReceiptResponse recordPlantReceipt(
            @Parameter(description = "UUID of the shipment", required = true, example = "55555555-5555-5555-5555-555555555555")
            @PathVariable UUID id,
            @Valid @RequestBody PlantReceiptRequest request) {
        return receiptService.record(id, request);
    }

    @Operation(
            summary = "Get plant receipt for shipment [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER
                    + "Retrieves the recorded processing plant receipt and any itemized lot breakdown for a shipment."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Plant receipt retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid shipment UUID format",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Full authentication is required",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Access denied: insufficient role privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Shipment or plant receipt not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/{id}/receipt")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    public PlantReceiptResponse getPlantReceipt(
            @Parameter(description = "UUID of the shipment", required = true, example = "55555555-5555-5555-5555-555555555555")
            @PathVariable UUID id) {
        return receiptService.get(id);
    }

    @Operation(
            summary = "List logistics audit events for shipment [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER
                    + "Returns a paginated chronological list of immutable logistics audit events (`eventAt` ascending, then `id` ascending) for the specified shipment."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Logistics events retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid shipment UUID or paging parameters out of range",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Full authentication is required",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Access denied: insufficient role privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Shipment not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/{id}/events")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    public PageResponse<LogisticsEventResponse> events(
            @Parameter(description = "UUID of the shipment", required = true, example = "55555555-5555-5555-5555-555555555555")
            @PathVariable UUID id,
            @Parameter(description = "Zero-based page index (>= 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (1 to 100)", example = "20")
            @RequestParam(defaultValue = "20") int size) {
        checkPaging(page, size);
        return eventService.list(id, page, size);
    }

    private static void checkPaging(int page, int size) {
        if (page < 0) {
            throw new BadRequestException("page must be >= 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
    }
}
