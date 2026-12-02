package com.mpeda.app.controller;


import com.mpeda.app.dto.GpsPointRequest;
import com.mpeda.app.dto.GpsPointResponse;
import com.mpeda.app.exception.ErrorResponse;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.HaulService;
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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/hauls")
@Tag(
        name = "Hauls & GPS Tracking",
        description = "Endpoints for capturing vessel GPS coordinates associated with fishing hauls."
)
public class HaulController {

    private final HaulService haulService;

    public HaulController(HaulService haulService) {
        this.haulService = haulService;
    }

    // 8. Capture GPS point
    // POST - http://localhost:8083/api/v1/hauls/{haulId}/gps
    @Operation(
            summary = "Capture GPS point for a haul [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Records a GPS coordinate ping (latitude, longitude, capture timestamp, and optional accuracy) \
                    for an existing fishing haul.

                    **Idempotency:** Replaying the same `(haulId, capturedAt, latitude, longitude)` returns the \
                    existing `GpsPointResponse` without inserting a duplicate row.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "GPS point captured (or replayed idempotently) successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = GpsPointResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Validation failed (e.g., latitude out of [-90, 90], longitude out of [-180, 180], negative accuracyMeters, or missing required fields)",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer JWT"),
            @ApiResponse(
                    responseCode = "404",
                    description = "Haul not found for the given haulId",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    @PostMapping("/{haulId}/gps")
    public ResponseEntity<GpsPointResponse> captureGpsPoint(
            @Parameter(description = "UUID of the haul to attach the GPS reading to", required = true, example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d")
            @PathVariable UUID haulId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "GPS coordinate payload with capture timestamp",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = GpsPointRequest.class),
                            examples = {
                                    @ExampleObject(
                                            name = "Standard GPS Ping",
                                            summary = "GPS reading with horizontal accuracy",
                                            value = """
                                                    {
                                                      "latitude": 9.931233,
                                                      "longitude": 76.267304,
                                                      "capturedAt": "2026-10-15T07:15:00Z",
                                                      "accuracyMeters": 4.50
                                                    }
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "Minimal GPS Ping",
                                            summary = "GPS reading without optional accuracyMeters",
                                            value = """
                                                    {
                                                      "latitude": 10.015860,
                                                      "longitude": 76.192410,
                                                      "capturedAt": "2026-10-15T08:00:00Z"
                                                    }
                                                    """
                                    )
                            }
                    )
            )
            @Valid @RequestBody GpsPointRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(haulService.captureGpsPoint(haulId, request));
    }
}