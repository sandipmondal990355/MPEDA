package com.mpeda.app.controller;

import com.mpeda.app.dto.logistics.AssignTransportationRequest;
import com.mpeda.app.dto.logistics.LogisticsResponse;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
                                      "lots": ["LOT-20261209-301DA56D", "LOT-20261209-0C4009BD"],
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
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @PostMapping("/assign-transportation")
    public ResponseEntity<LogisticsResponse> assignTransportation(
            @Valid @RequestBody AssignTransportationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(logisticsService.assignTransportation(request));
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
}
