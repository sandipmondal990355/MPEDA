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
@Tag(name = "Quantity Balances & Ledger", description = "Endpoints for checking live inventory balances and auditing inventory movements")
public class QuantityBalanceController {

    private final QuantityBalanceService quantityBalanceService;

    @GetMapping("/quantity-balances")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get quantity balances [🔒 ANY_STAKEHOLDER]",
        description = "**Required Roles:** Any authenticated stakeholder (`MPEDA_OFFICER`, `VESSEL_OPERATOR`, `AGENT`, `EXPORTER`, `PROCESSING_UNIT`)\n\n" +
                      "Retrieves current available, reserved, and confirmed quantities by lot and criteria."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Balances retrieved successfully")
    })
    public ResponseEntity<ApiResponse<List<QuantityBalanceResponse>>> getQuantityBalances(
            @Parameter(description = "Optional filter by source lot ID") @RequestParam(required = false) UUID sourceLotId,
            @Parameter(description = "Optional filter by source type (e.g. CATCH, VESSEL)") @RequestParam(required = false) String sourceType,
            @Parameter(description = "Optional filter by source ID") @RequestParam(required = false) UUID sourceId,
            @Parameter(description = "Optional filter by species ID") @RequestParam(required = false) UUID speciesId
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
        description = "**Required Roles:** `ROLE_MPEDA_OFFICER`, `ROLE_VESSEL_OPERATOR`, `ROLE_AGENT`, or `ROLE_PROCESSING_UNIT`\n\n" +
                      "Initializes quantity balance for a source lot."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Balance initialized successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Bad Request"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Balance already exists for this lot")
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
                      "Fetches immutable audit log of inventory movements (RESERVE, RELEASE, CONFIRM, ADJUST)."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Quantity ledger entries retrieved successfully")
    })
    public ResponseEntity<ApiResponse<PagedResponse<QuantityLedgerResponse>>> getQuantityLedger(
            @Parameter(description = "Filter by source lot ID") @RequestParam(required = false) UUID sourceLotId,
            @Parameter(description = "Filter by date from") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateFrom,
            @Parameter(description = "Filter by date to") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateTo,
            @Parameter(description = "Page number (0-indexed)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size
    ) {
        log.info("REST request to get quantity ledger: sourceLotId={}, dateFrom={}, dateTo={}, page={}, size={}",
                sourceLotId, dateFrom, dateTo, page, size);
        PagedResponse<QuantityLedgerResponse> response = quantityBalanceService.getQuantityLedger(sourceLotId, dateFrom, dateTo, page, size);
        return ResponseEntity.ok(ApiResponse.success(response, "Quantity ledger retrieved successfully"));
    }
}
