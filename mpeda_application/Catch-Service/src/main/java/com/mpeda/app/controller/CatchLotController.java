package com.mpeda.app.controller;

import com.mpeda.app.dto.catchlot.CatchLotResponse;
import com.mpeda.app.dto.catchlot.CreateCatchLotRequest;
import com.mpeda.app.dto.catchlot.TripCatchLotsResponse;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.sevice.CatchLotService;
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
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catch-lots")
@RequiredArgsConstructor
@Validated
@Tag(
        name = "Catch Lots (Actual Weight)",
        description = "Endpoints for generating species-wise catch lots from the Actual Weight page and fetching lots by trip"
)
public class CatchLotController {

    private final CatchLotService catchLotService;

    @Operation(
            summary = "Generate species-wise catch lots [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Accepts a list of species-wise catch lot payloads and saves each record as an individual row in `catch_lots`.
                    Automatically enriches `vesselData`, `tripData`, and `vesselOwner` from `vessel_trip` DB when available,
                    resolves `speciesName` from master data, and confirms any `RESERVED` procurements for each `(vesselId, tripId, speciesId)` (releasing the 30-minute lock).
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "List of species-wise catch lots to create",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = CreateCatchLotRequest.class)),
                    examples = @ExampleObject(
                            name = "Generate Catch Lots for Multiple Species",
                            value = """
                                    [
                                      {
                                        "vesselId": "33333333-3333-3333-3333-333333333333",
                                        "tripId": "94db4b53-628e-4340-bcd4-c028b053daef",
                                        "speciesId": "9026192c-c6ad-4164-a952-37ceede32032",
                                        "quantity": 824.500,
                                        "unit": "KG",
                                        "buyerId": "11111111-1111-1111-1111-111111111111",
                                        "sellerId": "22222222-2222-2222-2222-222222222222",
                                        "vesselOwner": "R. Menon",
                                        "date": "2026-12-07T12:00:00Z"
                                      }
                                    ]
                                    """
                    )
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Catch lots generated successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error or empty request list"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "409", description = "Conflict - Duplicate lotNo")
    })
    @PostMapping
    public ResponseEntity<List<CatchLotResponse>> generateCatchLots(
            @RequestBody @NotEmpty(message = "At least one catch lot item is required")
            List<@Valid CreateCatchLotRequest> requests) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catchLotService.generateCatchLots(requests));
    }

    @Operation(
            summary = "Get catch lots by tripId and optional agentId [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Retrieves all species-wise catch lots generated for the given `tripId`, optionally filtered by `agentId` (`buyerId`), sorted by `createdAt` descending.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Catch lots retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format for tripId or agentId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping("/trip/{tripId}")
    public ResponseEntity<TripCatchLotsResponse> getLotsByTripId(
            @Parameter(
                    description = "UUID of the fishing trip",
                    required = true,
                    example = "94db4b53-628e-4340-bcd4-c028b053daef"
            )
            @PathVariable("tripId") UUID tripId,
            @Parameter(
                    description = "Optional filter by agent (buyer) UUID",
                    example = "11111111-1111-1111-1111-111111111111"
            )
            @RequestParam(value = "agentId", required = false) UUID agentId) {
        return ResponseEntity.ok(catchLotService.getLotsByTripId(tripId, agentId));
    }
}
