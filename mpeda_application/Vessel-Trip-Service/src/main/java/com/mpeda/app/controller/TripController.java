package com.mpeda.app.controller;

import com.mpeda.app.dto.*;
import com.mpeda.app.enums.TripStatus;
import com.mpeda.app.exception.ErrorResponse;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.HaulService;
import com.mpeda.app.service.LandingService;
import com.mpeda.app.service.TripEventService;
import com.mpeda.app.service.TripService;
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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/trips")
@Validated
@Tag(
        name = "Vessel Trips",
        description = "Endpoints for starting and completing vessel trips, managing fishing hauls, querying GPS trails, synchronizing offline events, viewing trip event history, and retrieving home-port landing summaries."
)
public class TripController {

    private final TripService tripService;
    private final HaulService haulService;
    private final TripEventService tripEventService;
    private final LandingService landingService;

    public TripController(TripService tripService, HaulService haulService, TripEventService tripEventService, LandingService landingService) {
        this.tripService = tripService;
        this.haulService = haulService;
        this.tripEventService = tripEventService;
        this.landingService = landingService;
    }

    // 1. Create trip
    // POST - http://localhost:8083/api/v1/trips
//    @PostMapping
//    public ResponseEntity<TripResponse> createTrip(@Valid @RequestBody CreateTripRequest request) {
//        return ResponseEntity.status(HttpStatus.CREATED).body(tripService.createTrip(request));
//    }

    // 2. Search trips
    // GET - http://localhost:8083/api/v1/trips?vesselId=7f1c2a90-3b6e-4c1d-9a55-0a1b2c3d4e5f&status=ACTIVE&dateFrom=2026-10-01T00:00:00Z&dateTo=2026-10-31T23:59:59Z&page=0&size=20
    @Operation(
            summary = "Search vessel trips [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Returns a paginated list of vessel trips sorted by `createdAt` descending, optionally filtered by \
                    `vesselId`, `status` (`DRAFT`, `ACTIVE`, `ARRIVED`, `CLOSED`, `CANCELLED`), and ISO-8601 date range \
                    (`dateFrom` .. `dateTo`). Each item is enriched with departure and arrival GPS coordinates from trip events.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Paginated trips retrieved successfully"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid query parameters (e.g., dateFrom is after dateTo, invalid TripStatus, invalid ISO-8601 timestamp, or page/size out of bounds)",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer JWT"),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    @GetMapping
    public ResponseEntity<PageResponse<TripResponse>> searchTrips(
            @Parameter(description = "[OPTIONAL] Filter by fishing vessel UUID", example = "7f1c2a90-3b6e-4c1d-9a55-0a1b2c3d4e5f")
            @RequestParam(required = false) UUID vesselId,
            @Parameter(description = "[OPTIONAL] Filter by trip lifecycle status (DRAFT, ACTIVE, ARRIVED, CLOSED, CANCELLED)", example = "ACTIVE")
            @RequestParam(required = false) TripStatus status,
            @Parameter(description = "[OPTIONAL] Start of date range filter in ISO-8601 format (e.g. 2026-10-01T00:00:00Z)", example = "2026-10-01T00:00:00Z")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateFrom,
            @Parameter(description = "[OPTIONAL] End of date range filter in ISO-8601 format (must not be before dateFrom)", example = "2026-10-31T23:59:59Z")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateTo,
            @Parameter(description = "Zero-based page index (minimum 0)", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1 to 100)", example = "20")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        TripSearchCriteria criteria = new TripSearchCriteria(vesselId, status, dateFrom, dateTo);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(tripService.searchTrips(criteria, pageable));
    }

    // 3. Get trip
    // GET - http://localhost:8083/api/v1/trips/{tripId}
    @Operation(
            summary = "Get trip by ID [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Fetches full details for a single vessel trip by its UUID, including departure and arrival coordinates \
                    extracted from recorded trip events.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Trip details retrieved successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = TripResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed tripId UUID",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer JWT"),
            @ApiResponse(
                    responseCode = "404",
                    description = "Trip not found for the given tripId",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    @GetMapping("/{tripId}")
    public ResponseEntity<TripResponse> getTrip(
            @Parameter(description = "UUID of the trip to retrieve", required = true, example = "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d")
            @PathVariable UUID tripId) {
        return ResponseEntity.ok(tripService.getTrip(tripId));
    }

    // 4. Update trip
    // PUT - http://localhost:8083/api/v1/trips/{tripId}
//    @PutMapping("/{tripId}")
//    public ResponseEntity<TripResponse> updateTrip(@PathVariable UUID tripId,
//                                                   @Valid @RequestBody UpdateTripRequest request) {
//        return ResponseEntity.ok(tripService.updateTrip(tripId, request));
//    }

    // 5. Start trip
    // POST - http://localhost:8083/api/v1/trips/{tripId}/start
    @Operation(
            summary = "Start a new vessel trip [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Creates and activates a new fishing trip (`status = ACTIVE`), generates a unique `tripNo`, and \
                    records a `TRIP_STARTED` event with departure GPS coordinates.

                    **Business Rules & Idempotency:**
                    - Replaying the exact same `(vesselId, masterUserId, departureAt)` returns the already-created trip.
                    - `expectedReturnAt` must not be before `departureAt` (`400 Bad Request`).
                    - A vessel cannot have more than one `ACTIVE` trip simultaneously (`409 Conflict`).
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Trip started (or replayed idempotently) successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = TripResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Validation failed or expectedReturnAt is before departureAt",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer JWT"),
            @ApiResponse(
                    responseCode = "409",
                    description = "Vessel already has an ACTIVE trip",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    @PostMapping("/start")
    public ResponseEntity<TripResponse> startTrip(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Departure details, captain info, crew count, and starting GPS coordinates",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = StartTripRequest.class),
                            examples = @ExampleObject(
                                    name = "Start Multi-Day Trawler Trip",
                                    summary = "Standard trip departure from Cochin Fisheries Harbour",
                                    value = """
                                            {
                                              "vesselId": "7f1c2a90-3b6e-4c1d-9a55-0a1b2c3d4e5f",
                                              "masterUserId": "2a4e8c10-6b2d-4f9e-8c11-9b8a7c6d5e4f",
                                              "captainName": "Ramesh Nair",
                                              "departurePortId": "5d2e9a40-1c7b-4e8a-9f33-112233445566",
                                              "departureAt": "2026-10-15T05:00:00Z",
                                              "departureTime": "10:30:00",
                                              "expectedReturnAt": "2026-10-17T18:00:00Z",
                                              "crewMemberSize": 8,
                                              "latitude": 9.967120,
                                              "longitude": 76.245680
                                            }
                                            """
                            )
                    )
            )
            @Valid @RequestBody StartTripRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tripService.startTrip(request));
    }

    // 6. Record arrival
    // POST - http://localhost:8083/api/v1/trips/{tripId}/arrival
    @Operation(
            summary = "Record trip arrival at port [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Transitions an `ACTIVE` trip to `ARRIVED`, stores `arrivalAt`, and records a `TRIP_COMPLETED` event \
                    with landing GPS coordinates.

                    **Business Rules & Idempotency:**
                    - If the trip is already `ARRIVED` with the exact same `arrivalAt` instant, the call is idempotent and returns `200 OK`.
                    - If the trip is `ARRIVED` with a different `arrivalAt`, or is not in `ACTIVE` state, returns `409 Conflict`.
                    - `arrivalAt` must not be before the trip's `departureAt` (`400 Bad Request`).
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Arrival recorded (or replayed idempotently) successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = TripResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Validation failed or arrivalAt is before departureAt",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer JWT"),
            @ApiResponse(
                    responseCode = "404",
                    description = "Trip not found for the given tripId",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Trip is not ACTIVE, or arrival was already recorded with a different timestamp",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    @PostMapping("/{tripId}/arrival")
    public ResponseEntity<TripResponse> recordArrival(
            @Parameter(description = "UUID of the ACTIVE trip arriving at port", required = true, example = "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d")
            @PathVariable UUID tripId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Arrival timestamp and port GPS coordinates",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = RecordArrivalRequest.class),
                            examples = @ExampleObject(
                                    name = "Record Port Arrival",
                                    summary = "Vessel arrival at Cochin Fisheries Harbour",
                                    value = """
                                            {
                                              "arrivalAt": "2026-10-16T14:30:00Z",
                                              "latitude": 9.967120,
                                              "longitude": 76.245680
                                            }
                                            """
                            )
                    )
            )
            @Valid @RequestBody RecordArrivalRequest request) {
        return ResponseEntity.ok(tripService.recordArrival(tripId, request));
    }

    // 7. Create haul
    // POST - http://localhost:8083/api/v1/trips/{tripId}/hauls
    @Operation(
            summary = "Create a fishing haul for an active trip [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Logs a new fishing haul (`status = OPEN`) under an `ACTIVE` trip and records a `HAUL_CREATED` event.

                    **Business Rules & Idempotency:**
                    - Trip must exist (`404 Not Found`) and be in `ACTIVE` status (`409 Conflict`).
                    - `startedAt` must not be before the trip's `departureAt` (`400 Bad Request`).
                    - Replaying the same `(tripId, haulNo, gearId, startedAt)` returns the existing haul idempotently; \
                      reusing the same `haulNo` with different `gearId` or `startedAt` returns `409 Conflict`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Haul created (or replayed idempotently) successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = HaulResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Validation failed or haul startedAt is before trip departureAt",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer JWT"),
            @ApiResponse(
                    responseCode = "404",
                    description = "Trip not found for the given tripId",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Trip is not ACTIVE, or haulNo already exists on this trip with different details",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    @PostMapping("/{tripId}/hauls")
    public ResponseEntity<HaulResponse> createHaul(
            @Parameter(description = "UUID of the ACTIVE trip", required = true, example = "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d")
            @PathVariable UUID tripId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Haul details including haulNo, start timestamp, optional gearId and FAO areaCode",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CreateHaulRequest.class),
                            examples = {
                                    @ExampleObject(
                                            name = "Full Haul Payload",
                                            summary = "Haul with gearId and areaCode",
                                            value = """
                                                    {
                                                      "haulNo": "HAUL-001",
                                                      "gearId": "8f4b2c10-9d3e-4a12-b8f0-123456789abc",
                                                      "startedAt": "2026-10-15T06:30:00Z",
                                                      "areaCode": "FAO-51-KL"
                                                    }
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "Minimal Haul Payload",
                                            summary = "Haul with only mandatory fields",
                                            value = """
                                                    {
                                                      "haulNo": "HAUL-002",
                                                      "startedAt": "2026-10-15T10:15:00Z"
                                                    }
                                                    """
                                    )
                            }
                    )
            )
            @Valid @RequestBody CreateHaulRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(haulService.createHaul(tripId, request));
    }

    // 9. List hauls
    // GET - http://localhost:8083/api/v1/trips/{tripId}/hauls
    @Operation(
            summary = "List hauls for a trip [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Returns a paginated list of fishing hauls belonging to the specified trip, sorted chronologically \
                    by `startedAt` ascending.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Paginated hauls retrieved successfully"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid tripId UUID or pagination parameters",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer JWT"),
            @ApiResponse(
                    responseCode = "404",
                    description = "Trip not found for the given tripId",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    @GetMapping("/{tripId}/hauls")
    public ResponseEntity<PageResponse<HaulResponse>> listHauls(
            @Parameter(description = "UUID of the trip", required = true, example = "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d")
            @PathVariable UUID tripId,
            @Parameter(description = "Zero-based page index (minimum 0)", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1 to 100)", example = "20")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "startedAt"));
        return ResponseEntity.ok(haulService.listHauls(tripId, pageable));
    }

    // 10. Get GPS trail
    // GET - http://localhost:8083/api/v1/trips/{tripId}/gps-trail
    @Operation(
            summary = "Get GPS trail for a trip [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves the chronological GPS coordinate trail across all hauls of a trip, optionally filtered \
                    by an ISO-8601 capture time window (`from` .. `to`).
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "GPS trail retrieved successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, array = @ArraySchema(schema = @Schema(implementation = GpsPointResponse.class)))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid tripId UUID, malformed ISO-8601 timestamp, or from is after to",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer JWT"),
            @ApiResponse(
                    responseCode = "404",
                    description = "Trip not found for the given tripId",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    @GetMapping("/{tripId}/gps-trail")
    public ResponseEntity<List<GpsPointResponse>> getGpsTrail(
            @Parameter(description = "UUID of the trip", required = true, example = "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d")
            @PathVariable UUID tripId,
            @Parameter(description = "[OPTIONAL] Inclusive start timestamp in ISO-8601 format (e.g. 2026-10-15T06:00:00Z)", example = "2026-10-15T06:00:00Z")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @Parameter(description = "[OPTIONAL] Inclusive end timestamp in ISO-8601 format (must not be before from)", example = "2026-10-15T18:00:00Z")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to) {

        return ResponseEntity.ok(haulService.getGpsTrail(tripId, from, to));
    }

    // 11. Offline sync
    // POST - http://localhost:8083/api/v1/trips/offline-sync
    @Operation(
            summary = "Synchronize offline trip events [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Processes a batch of 1 to 500 offline trip events queued by a mobile or onboard vessel device. \
                    Each event is evaluated individually and reported with status `APPLIED`, `DUPLICATE`, or `REJECTED`:
                    - **`APPLIED`**: New event persisted on an open (`DRAFT`, `ACTIVE`, or `ARRIVED`) trip.
                    - **`DUPLICATE`**: `clientTransactionId` already exists for the same `tripId` (idempotent skip).
                    - **`REJECTED`**: Target `tripId` does not exist, or the trip is already `CLOSED` / `CANCELLED`.
                    - **`409 Conflict` (batch abort)**: If an event reuses a `clientTransactionId` that was already \
                      associated with a *different* `tripId`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Offline batch processed; inspect per-event SyncStatus (APPLIED, DUPLICATE, REJECTED) in results",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = SyncResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Validation failed (missing batch fields, empty events list, >500 events, or invalid nested event fields)",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer JWT"),
            @ApiResponse(
                    responseCode = "409",
                    description = "Idempotency key conflict: an event's clientTransactionId was already used for a different trip",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    @PostMapping("/offline-sync")
    public ResponseEntity<SyncResponse> synchronize(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Batch of offline trip events from a mobile/vessel device",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = OfflineSyncRequest.class),
                            examples = @ExampleObject(
                                    name = "Offline Event Batch",
                                    summary = "Sync two queued events from a vessel tablet",
                                    value = """
                                            {
                                              "clientTransactionId": "batch-dev01-20261015-01",
                                              "deviceId": "android-tablet-kl07-0042",
                                              "events": [
                                                {
                                                  "clientTransactionId": "evt-dev01-20261015-0001",
                                                  "tripId": "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
                                                  "eventType": "HAUL_STARTED",
                                                  "eventAt": "2026-10-15T08:45:00Z",
                                                  "actorUserId": "2a4e8c10-6b2d-4f9e-8c11-9b8a7c6d5e4f",
                                                  "payload": {
                                                    "haulNo": "HAUL-002",
                                                    "latitude": 9.9412,
                                                    "longitude": 76.1189
                                                  }
                                                },
                                                {
                                                  "clientTransactionId": "evt-dev01-20261015-0002",
                                                  "tripId": "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
                                                  "eventType": "CATCH_ESTIMATE",
                                                  "eventAt": "2026-10-15T11:20:00Z",
                                                  "payload": {
                                                    "estimatedKg": 420,
                                                    "species": "Indian Mackerel"
                                                  }
                                                }
                                              ]
                                            }
                                            """
                            )
                    )
            )
            @Valid @RequestBody OfflineSyncRequest request) {
        return ResponseEntity.ok(tripEventService.synchronize(request));
    }

    // 12. Trip event history
    // GET - http://localhost:8083/api/v1/trips/{tripId}/events
    @Operation(
            summary = "Get trip event history [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Returns a paginated audit trail of events recorded for the specified trip, sorted by `eventAt` descending.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Paginated trip event history retrieved successfully"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid tripId UUID or pagination parameters",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer JWT"),
            @ApiResponse(
                    responseCode = "404",
                    description = "Trip not found for the given tripId",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    @GetMapping("/{tripId}/events")
    public ResponseEntity<PageResponse<TripEventResponse>> getTripEvents(
            @Parameter(description = "UUID of the trip", required = true, example = "a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d")
            @PathVariable UUID tripId,
            @Parameter(description = "Zero-based page index (minimum 0)", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1 to 100)", example = "20")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "eventAt"));
        return ResponseEntity.ok(tripEventService.getTripEvents(tripId, pageable));
    }

    @Operation(
            summary = "Get today's landings for a home port [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Returns trips that have landed (`ARRIVED` or `CLOSED`) today or are `ACTIVE` with `expectedReturnAt` \
                    today in the configured business timezone (`Asia/Kolkata`) for a specified home port, sorted by \
                    landing/expected arrival time (earliest first by default) and enriched with vessel metadata from \
                    Master-Data-Service.

                    **Conditional Parameters:** At least one of `homePortId` or `homePortName` must be provided \
                    (`homePortId` takes precedence if both are supplied).
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Home-port landings for today retrieved successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = HomePortLandingResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Neither homePortId nor homePortName was provided, ambiguous homePortName matched multiple harbours, or invalid pagination parameters",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer JWT"),
            @ApiResponse(
                    responseCode = "404",
                    description = "Harbour not found in Master-Data-Service",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "502",
                    description = "Bad Gateway - Master-Data-Service unreachable or returned an error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    @GetMapping("/today")
    public ResponseEntity<HomePortLandingResponse> getTodaysLandings(
            @Parameter(description = "[CONDITIONAL] Home port / harbour UUID (either homePortId or homePortName is required)", example = "5d2e9a40-1c7b-4e8a-9f33-112233445566")
            @RequestParam(required = false) UUID homePortId,
            @Parameter(description = "[CONDITIONAL] Exact harbour name or code (case-insensitive) if homePortId is not supplied", example = "Cochin Fisheries Harbour")
            @RequestParam(required = false) String homePortName,
            @Parameter(description = "Zero-based page index (minimum 0)", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1 to 100)", example = "20")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @Parameter(description = "Sort direction by arrival time (ASC = earliest first, DESC = latest first)", example = "ASC")
            @RequestParam(defaultValue = "ASC") Sort.Direction sortDir) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDir, "arrivalAt"));
        return ResponseEntity.ok(landingService.getTodaysLandings(homePortId, homePortName, pageable));
    }

    // GET - http://localhost:8083/api/v1/trips/today/count
    @Operation(
            summary = "Get today's operational summary counts [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Returns today's operational summary card counts (`todaysLandings`, `pendingWeighing`, `completed`, \
                    `pendingPurchase`) for the current calendar day in `Asia/Kolkata`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Today's operational summary counts retrieved successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = TodayCountResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer JWT"),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    @GetMapping("/today/count")
    public ResponseEntity<TodayCountResponse> getTodayCounts() {
        return ResponseEntity.ok(landingService.getTodayCounts());
    }
}
