package com.mpeda.app.controller;

import com.mpeda.app.dto.procurement.VarianceReasonResponse;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.sevice.VarianceReasonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/variance-reasons")
@RequiredArgsConstructor
@Tag(
        name = "Variance Reasons",
        description = "Lookup endpoint for weight variance reasons dropdown on the Actual Weight page"
)
public class VarianceReasonController {

    private final VarianceReasonService varianceReasonService;

    @Operation(
            summary = "Get all variance reasons [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Fetches all weight variance reasons sorted alphabetically for populating the frontend dropdown."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Variance reasons retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    @GetMapping
    public ResponseEntity<List<VarianceReasonResponse>> getAllReasons() {
        return ResponseEntity.ok(varianceReasonService.getAllReasons());
    }
}
