package com.mpeda.app.controller;

import com.mpeda.app.dto.TraceabilityResponse;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.sevice.LotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/traceability")
@RequiredArgsConstructor
@Tag(
        name = "Lot Traceability",
        description = "Endpoints for end-to-end seafood traceability from commercial lot back to landing and source catches"
)
public class TraceabilityController {

    private final LotService lotService;

    // 11. Traceability chain
    @Operation(
            summary = "Get full traceability chain for a lot [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER + """
                    Returns the complete backward traceability chain for a given `lotId`, including the Lot details and allocations,
                    its parent Landing event, and all contributing source Catch records sorted chronologically by `caughtAt` and `createdAt`.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Traceability chain retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format for lotId"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @ApiResponse(responseCode = "404", description = "Lot not found")
    })
    @GetMapping("/{lotId}")
    public ResponseEntity<TraceabilityResponse> getTraceability(
            @Parameter(
                    description = "UUID of the commercial lot to trace",
                    required = true,
                    example = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"
            )
            @PathVariable("lotId") UUID lotId) {
        return ResponseEntity.ok(lotService.getTraceability(lotId));
    }
}