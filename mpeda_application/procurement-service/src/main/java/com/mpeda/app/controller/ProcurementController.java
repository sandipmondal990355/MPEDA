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
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/procurements")
@RequiredArgsConstructor
@Tag(name = "Procurements", description = "Endpoints for managing seafood procurement orders, line items, and purchase verification evidence")
public class ProcurementController {

    private final ProcurementService procurementService;

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_PROCUREMENT_WRITE)
    @Operation(
        summary = "Create procurement [🔒 MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, AGENT]",
        description = "**Required Roles:** MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, or AGENT\n\n" +
                      "Creates a new seafood procurement order in `DRAFT` status along with its initial purchased catch lot line item. " +
                      "Fields marked with `*` are mandatory. If `procurementNo` is omitted, a unique reference number is auto-generated. " +
                      "If `procurementDate` is omitted, the current timestamp is used."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Procurement creation payload (* indicates mandatory fields)",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = CreateProcurementRequest.class),
            examples = {
                @ExampleObject(
                    name = "Standard Procurement Order",
                    summary = "Create procurement with custom number and timestamp",
                    value = """
                    {
                      "procurementNo": "PROC-2026-0001",
                      "sellerId": "11111111-1111-1111-1111-111111111111",
                      "buyerId": "22222222-2222-2222-2222-222222222222",
                      "lotId": "33333333-3333-3333-3333-333333333333",
                      "quantity": 500.000,
                      "unit": "KG",
                      "procurementDate": "2026-06-15T10:30:00Z"
                    }
                    """
                ),
                @ExampleObject(
                    name = "Minimal Procurement (Auto-Generated Number)",
                    summary = "Create procurement letting the server generate procurementNo and procurementDate",
                    value = """
                    {
                      "sellerId": "11111111-1111-1111-1111-111111111111",
                      "buyerId": "22222222-2222-2222-2222-222222222222",
                      "lotId": "33333333-3333-3333-3333-333333333333",
                      "quantity": 250.500
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Procurement created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or invalid request payload"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, or AGENT role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Procurement number already exists")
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
                      "Search and filter procurement orders with pagination, sorted by `procurementDate` descending. " +
                      "Allowed `status` values: `DRAFT`, `RESERVED`, `CONFIRMED`, `CANCELLED`, `CLOSED`."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Procurements retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid query parameter format"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<PagedResponse<ProcurementResponse>>> searchProcurements(
            @Parameter(description = "Optional filter by buyer stakeholder UUID", example = "22222222-2222-2222-2222-222222222222") @RequestParam(required = false) UUID buyerId,
            @Parameter(description = "Optional filter by seller stakeholder UUID", example = "11111111-1111-1111-1111-111111111111") @RequestParam(required = false) UUID sellerId,
            @Parameter(description = "Optional filter by procurement status (DRAFT, RESERVED, CONFIRMED, CANCELLED, CLOSED)", example = "DRAFT") @RequestParam(required = false) ProcurementStatus status,
            @Parameter(description = "Optional filter by procurement date from (ISO-8601)", example = "2026-06-01T00:00:00Z") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateFrom,
            @Parameter(description = "Optional filter by procurement date to (ISO-8601)", example = "2026-06-30T23:59:59Z") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateTo,
            @Parameter(description = "Zero-based page number (default: 0)", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (default: 20)", example = "20") @RequestParam(defaultValue = "20") int size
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
        description = "**Required Roles:** Any authenticated stakeholder (`MPEDA_OFFICER`, `VESSEL_OPERATOR`, `AGENT`, `EXPORTER`, `PROCESSING_UNIT`)\n\n" +
                      "Retrieves full procurement order details including line items and attached purchase evidence documents."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Procurement details retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Procurement not found for the given UUID")
    })
    public ResponseEntity<ApiResponse<ProcurementResponse>> getProcurementById(
            @Parameter(description = "Procurement order UUID", required = true, example = "77777777-7777-7777-7777-777777777777") @PathVariable UUID id
    ) {
        log.info("REST request to get procurement by id: {}", id);
        ProcurementResponse response = procurementService.getProcurementById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Procurement details retrieved successfully"));
    }

    @PostMapping("/{id}/items")
    @PreAuthorize(SecurityRoles.HAS_PROCUREMENT_WRITE)
    @Operation(
        summary = "Add procurement item [🔒 MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, AGENT]",
        description = "**Required Roles:** MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, or AGENT\n\n" +
                      "Adds a catch lot line item to an existing active procurement. Rejected with `400 Bad Request` if the procurement status is `CANCELLED` or `CLOSED`."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Line item payload (* indicates mandatory fields)",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = AddProcurementItemRequest.class),
            examples = @ExampleObject(
                name = "Add Catch Lot Line Item",
                summary = "Add a 250 KG catch lot item",
                value = """
                {
                  "lotId": "33333333-3333-3333-3333-333333333333",
                  "quantity": 250.000,
                  "unit": "KG"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Procurement item added successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or procurement is CANCELLED / CLOSED"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, or AGENT role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Procurement not found for the given UUID"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Database constraint violation")
    })
    public ResponseEntity<ApiResponse<ProcurementItemResponse>> addProcurementItem(
            @Parameter(description = "Procurement order UUID", required = true, example = "77777777-7777-7777-7777-777777777777") @PathVariable UUID id,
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
        description = "**Required Roles:** MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, or AGENT\n\n" +
                      "Attaches document proof (such as `INVOICE`, `RECEIPT`, `WEIGHT_SLIP`, or `AUCTION_CHIT`) to a procurement order."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Purchase evidence payload (* indicates mandatory fields)",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = AttachEvidenceRequest.class),
            examples = {
                @ExampleObject(
                    name = "Attach Invoice Evidence",
                    summary = "Attach an invoice document reference",
                    value = """
                    {
                      "documentId": "44444444-4444-4444-4444-444444444444",
                      "documentType": "INVOICE"
                    }
                    """
                ),
                @ExampleObject(
                    name = "Attach Weight Slip Evidence",
                    summary = "Attach a landing center weight slip reference",
                    value = """
                    {
                      "documentId": "44444444-4444-4444-4444-444444444445",
                      "documentType": "WEIGHT_SLIP"
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Evidence attached successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or invalid request payload"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires MPEDA_OFFICER, EXPORTER, PROCESSING_UNIT, or AGENT role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Procurement not found for the given UUID")
    })
    public ResponseEntity<ApiResponse<PurchaseEvidenceResponse>> attachEvidence(
            @Parameter(description = "Procurement order UUID", required = true, example = "77777777-7777-7777-7777-777777777777") @PathVariable UUID id,
            @Valid @RequestBody AttachEvidenceRequest request
    ) {
        log.info("REST request to attach evidence to procurement {}: documentId={}, documentType={}",
                id, request.getDocumentId(), request.getDocumentType());
        PurchaseEvidenceResponse response = procurementService.attachEvidence(id, request);
        return new ResponseEntity<>(ApiResponse.success(response, "Evidence attached successfully"), HttpStatus.CREATED);
    }
}
