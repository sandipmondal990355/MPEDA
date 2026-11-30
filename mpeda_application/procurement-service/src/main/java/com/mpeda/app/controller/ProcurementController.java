package com.mpeda.app.controller;

import com.mpeda.app.dto.request.AddProcurementItemRequest;
import com.mpeda.app.dto.request.AttachEvidenceRequest;
import com.mpeda.app.dto.request.CreateProcurementRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.ProcurementItemResponse;
import com.mpeda.app.dto.response.ProcurementResponse;
import com.mpeda.app.dto.response.PurchaseEvidenceResponse;
import com.mpeda.app.entity.enums.ProcurementStatus;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.ProcurementService;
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
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/procurements")
@RequiredArgsConstructor
@Tag(name = "Procurements", description = "Endpoints for managing seafood procurement orders, items, and verification evidence")
public class ProcurementController {

    private final ProcurementService procurementService;

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_PROCUREMENT_WRITE)
    @Operation(
        summary = "Create procurement [🔒 MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, AGENT]",
        description = "**Required Roles:** `ROLE_MPEDA_OFFICER`, `ROLE_EXPORTER`, `ROLE_PROCESSING_UNIT`, or `ROLE_AGENT`\n\n" +
                      "Creates a new seafood procurement order along with its initial purchased line item."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Procurement created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed / Bad Request"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Duplicate procurement number")
    })
    public ResponseEntity<ApiResponse<ProcurementResponse>> createProcurement(
            @Valid @RequestBody CreateProcurementRequest request
    ) {
        log.info("REST request to create procurement for seller: {}, buyer: {}", request.getSellerId(), request.getBuyerId());
        ProcurementResponse response = procurementService.createProcurement(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Procurement created successfully"), HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Search procurements [🔒 ANY_STAKEHOLDER]",
        description = "**Required Roles:** Any authenticated stakeholder (`MPEDA_OFFICER`, `VESSEL_OPERATOR`, `AGENT`, `EXPORTER`, `PROCESSING_UNIT`)\n\n" +
                      "Search and filter procurements with pagination."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Procurements retrieved successfully")
    })
    public ResponseEntity<ApiResponse<PagedResponse<ProcurementResponse>>> searchProcurements(
            @Parameter(description = "Filter by buyer ID") @RequestParam(required = false) UUID buyerId,
            @Parameter(description = "Filter by seller ID") @RequestParam(required = false) UUID sellerId,
            @Parameter(description = "Filter by procurement status") @RequestParam(required = false) ProcurementStatus status,
            @Parameter(description = "Filter by procurement date from") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateFrom,
            @Parameter(description = "Filter by procurement date to") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateTo,
            @Parameter(description = "Page number (0-indexed)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size
    ) {
        log.info("REST request to search procurements: buyerId={}, sellerId={}, status={}, page={}, size={}",
                buyerId, sellerId, status, page, size);
        PagedResponse<ProcurementResponse> response = procurementService.searchProcurements(buyerId, sellerId, status, dateFrom, dateTo, page, size);
        return ResponseEntity.ok(ApiResponse.success(response, "Procurements retrieved successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get procurement by ID [🔒 ANY_STAKEHOLDER]",
        description = "**Required Roles:** Any authenticated stakeholder\n\n" +
                      "Retrieve procurement details including line items and purchase evidence."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Procurement retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Procurement not found")
    })
    public ResponseEntity<ApiResponse<ProcurementResponse>> getProcurementById(
            @Parameter(description = "Procurement UUID") @PathVariable UUID id
    ) {
        log.info("REST request to get procurement by id: {}", id);
        ProcurementResponse response = procurementService.getProcurementById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Procurement details retrieved successfully"));
    }

    @PostMapping("/{id}/items")
    @PreAuthorize(SecurityRoles.HAS_PROCUREMENT_WRITE)
    @Operation(
        summary = "Add procurement item [🔒 MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, AGENT]",
        description = "**Required Roles:** `ROLE_MPEDA_OFFICER`, `ROLE_EXPORTER`, `ROLE_PROCESSING_UNIT`, or `ROLE_AGENT`\n\n" +
                      "Adds a line item to an existing active procurement."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Item added successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Bad request / Invalid state"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Procurement not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict")
    })
    public ResponseEntity<ApiResponse<ProcurementItemResponse>> addProcurementItem(
            @Parameter(description = "Procurement UUID") @PathVariable UUID id,
            @Valid @RequestBody AddProcurementItemRequest request
    ) {
        log.info("REST request to add item to procurement {}: lotId={}, quantity={}", id, request.getLotId(), request.getQuantity());
        ProcurementItemResponse response = procurementService.addProcurementItem(id, request);
        return new ResponseEntity<>(ApiResponse.success(response, "Procurement item added successfully"), HttpStatus.CREATED);
    }

    @PostMapping("/{id}/evidence")
    @PreAuthorize(SecurityRoles.HAS_PROCUREMENT_WRITE)
    @Operation(
        summary = "Attach procurement evidence [🔒 MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, AGENT]",
        description = "**Required Roles:** `ROLE_MPEDA_OFFICER`, `ROLE_EXPORTER`, `ROLE_PROCESSING_UNIT`, or `ROLE_AGENT`\n\n" +
                      "Attaches document proof / invoice / receipt evidence to a procurement."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Evidence attached successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Bad request"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Procurement not found")
    })
    public ResponseEntity<ApiResponse<PurchaseEvidenceResponse>> attachEvidence(
            @Parameter(description = "Procurement UUID") @PathVariable UUID id,
            @Valid @RequestBody AttachEvidenceRequest request
    ) {
        log.info("REST request to attach evidence to procurement {}: documentId={}, documentType={}",
                id, request.getDocumentId(), request.getDocumentType());
        PurchaseEvidenceResponse response = procurementService.attachEvidence(id, request);
        return new ResponseEntity<>(ApiResponse.success(response, "Evidence attached successfully"), HttpStatus.CREATED);
    }
}
