package com.mpeda.app.controller;

import com.mpeda.app.dto.request.InitializeBalanceRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.QuantityBalanceResponse;
import com.mpeda.app.dto.response.QuantityLedgerResponse;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.QuantityBalanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Quantity Balances & Ledger", description = "Endpoints for initializing and checking live catch lot inventory balances and auditing quantity ledger movements")
public class QuantityBalanceController {

    private final QuantityBalanceService quantityBalanceService;

    @GetMapping("/quantity-balances")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get quantity balances [🔒 ANY_STAKEHOLDER]",
        description = "**Required Roles:** Any authenticated stakeholder (`MPEDA_OFFICER`, `VESSEL_OPERATOR`, `AGENT`, `EXPORTER`, `PROCESSING_UNIT`)\n\n" +
                      "Retrieves current total, reserved, allocated, and available quantities by source lot or returns all balances when no filter is supplied."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Quantity balances retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<List<QuantityBalanceResponse>>> getQuantityBalances(
            @Parameter(description = "Optional filter by source catch lot UUID", example = "33333333-3333-3333-3333-333333333333") @RequestParam(required = false) UUID sourceLotId,
            @Parameter(description = "Optional filter by source type (e.g., CATCH, VESSEL)", example = "CATCH") @RequestParam(required = false) String sourceType,
            @Parameter(description = "Optional filter by source entity UUID", example = "11111111-1111-1111-1111-111111111111") @RequestParam(required = false) UUID sourceId,
            @Parameter(description = "Optional filter by marine species UUID", example = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb") @RequestParam(required = false) UUID speciesId
    ) {
        log.info("REST request to get quantity balances: sourceLotId={}, sourceType={}, sourceId={}, speciesId={}",
                sourceLotId, sourceType, sourceId, speciesId);
        List<QuantityBalanceResponse> balances = quantityBalanceService.getQuantityBalances(sourceLotId, sourceType, sourceId, speciesId);
        return ResponseEntity.ok(ApiResponse.success(balances, "Quantity balances retrieved successfully"));
    }

    @PostMapping("/quantity-balances/initialize")
    @PreAuthorize(SecurityRoles.HAS_BALANCE_WRITE)
    @Operation(
        summary = "Initialize lot quantity balance [🔒 MPEDA_OFFICER, VESSEL_OPERATOR, AGENT, PROCESSING_UNIT]",
        description = "**Required Roles:** MPEDA_OFFICER, VESSEL_OPERATOR, AGENT, or PROCESSING_UNIT\n\n" +
                      "Initializes the quantity balance record for a source catch lot and writes an `ADJUST` entry to the quantity ledger. " +
                      "Returns `409 Conflict` if a balance record already exists for the specified `sourceLotId`."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Balance initialization payload (* indicates mandatory fields)",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = InitializeBalanceRequest.class),
            examples = @ExampleObject(
                name = "Initialize Catch Lot Balance",
                summary = "Initialize 1000 KG available balance for a catch lot",
                value = """
                {
                  "sourceLotId": "33333333-3333-3333-3333-333333333333",
                  "totalQuantity": 1000.000
                }
                """
            )
        )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Quantity balance initialized successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or negative totalQuantity"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires MPEDA_OFFICER, VESSEL_OPERATOR, AGENT, or PROCESSING_UNIT role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Quantity balance record already exists for this source lot")
    })
    public ResponseEntity<ApiResponse<QuantityBalanceResponse>> initializeBalance(
            @Valid @RequestBody InitializeBalanceRequest request
    ) {
        log.info("REST request to initialize quantity balance for lot: {}, total: {}",
                request.getSourceLotId(), request.getTotalQuantity());
        QuantityBalanceResponse response = quantityBalanceService.initializeBalance(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Quantity balance initialized successfully"), HttpStatus.CREATED);
    }

    @GetMapping("/quantity-ledger")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get quantity ledger [🔒 ANY_STAKEHOLDER]",
        description = "**Required Roles:** Any authenticated stakeholder (`MPEDA_OFFICER`, `VESSEL_OPERATOR`, `AGENT`, `EXPORTER`, `PROCESSING_UNIT`)\n\n" +
                      "Fetches paginated immutable audit log of catch lot inventory movements (`RESERVE`, `RELEASE`, `CONFIRM`, `ADJUST`), sorted by `createdAt` descending."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Quantity ledger entries retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid query parameter format"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<PagedResponse<QuantityLedgerResponse>>> getQuantityLedger(
            @Parameter(description = "Optional filter by source catch lot UUID", example = "33333333-3333-3333-3333-333333333333") @RequestParam(required = false) UUID sourceLotId,
            @Parameter(description = "Optional filter by transaction date from (ISO-8601)", example = "2026-06-01T00:00:00Z") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateFrom,
            @Parameter(description = "Optional filter by transaction date to (ISO-8601)", example = "2026-06-30T23:59:59Z") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateTo,
            @Parameter(description = "Zero-based page number (default: 0)", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (default: 20)", example = "20") @RequestParam(defaultValue = "20") int size
    ) {
        log.info("REST request to get quantity ledger: sourceLotId={}, dateFrom={}, dateTo={}, page={}, size={}",
                sourceLotId, dateFrom, dateTo, page, size);
        PagedResponse<QuantityLedgerResponse> response = quantityBalanceService.getQuantityLedger(sourceLotId, dateFrom, dateTo, page, size);
        return ResponseEntity.ok(ApiResponse.success(response, "Quantity ledger retrieved successfully"));
    }
}
