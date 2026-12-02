package com.mpeda.app.controller;

import com.mpeda.app.dto.ApiError;
import com.mpeda.app.dto.AuditEventResponse;
import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.RecordAuditEventRequest;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.AuditEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit")
@Tag(name = "Audit", description = "Immutable audit event ingestion, paginated audit log search, and chronological entity timelines.")
public class AuditController {

    private static final int MAX_PAGE_SIZE = 100;

    private final AuditEventService service;

    public AuditController(AuditEventService service) {
        this.service = service;
    }

    /** 201 when stored, 200 when the same correlationId+action+entity was already recorded (idempotent replay). */
    @Operation(
            summary = "Record an audit event [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER
                    + "Records an immutable audit trail entry.\n\n"
                    + "**Idempotency**: When `correlationId` is provided, re-sending the same "
                    + "`(correlationId, action, entityType, entityId)` returns HTTP `200 OK` with the originally "
                    + "stored event instead of creating a duplicate (`201 Created`).\n\n"
                    + "`actor.type`, `action`, and `entityType` are normalized to uppercase on storage. "
                    + "If `ipAddress` is omitted, the caller's remote IP is captured on a best-effort basis; "
                    + "if supplied, it must be a valid IPv4 or IPv6 address."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Audit event created and persisted",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AuditEventResponse.class))),
            @ApiResponse(responseCode = "200", description = "Idempotent replay — identical event for (correlationId, action, entityType, entityId) already exists",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AuditEventResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation failure, blank required field, malformed JSON, or invalid IPv4/IPv6 ipAddress",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — missing or invalid JWT Bearer token",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — caller lacks a recognized stakeholder role",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping("/events")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    public ResponseEntity<AuditEventResponse> record(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Audit event payload to record.",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = RecordAuditEventRequest.class),
                            examples = {
                                    @ExampleObject(
                                            name = "CatchRecorded",
                                            summary = "Catch creation event by Vessel Operator (with idempotency key)",
                                            value = """
                                                    {
                                                      "actor": {
                                                        "id": "a1b2c3d4-e5f6-4789-abcd-0123456789ef",
                                                        "type": "VESSEL_OPERATOR"
                                                      },
                                                      "action": "CATCH_RECORDED",
                                                      "entityType": "CATCH",
                                                      "entityId": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
                                                      "beforeData": null,
                                                      "afterData": {
                                                        "vesselId": "11111111-2222-3333-4444-555555555555",
                                                        "speciesId": "66666666-7777-8888-9999-000000000000",
                                                        "quantity": 1250.5,
                                                        "unit": "KG"
                                                      },
                                                      "correlationId": "corr-catch-2026-04-15-001",
                                                      "ipAddress": "192.168.1.45"
                                                    }
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "SubmissionApproved",
                                            summary = "MPEDA submission status transition with before/after snapshots",
                                            value = """
                                                    {
                                                      "actor": {
                                                        "id": "99999999-8888-7777-6666-555555555555",
                                                        "type": "MPEDA_OFFICER"
                                                      },
                                                      "action": "SUBMISSION_APPROVED",
                                                      "entityType": "MPEDA_SUBMISSION",
                                                      "entityId": "22222222-3333-4444-5555-666666666666",
                                                      "beforeData": {
                                                        "status": "SUBMITTED",
                                                        "referenceNo": "MPEDA-2026-0091"
                                                      },
                                                      "afterData": {
                                                        "status": "APPROVED",
                                                        "referenceNo": "MPEDA-2026-0091",
                                                        "remarks": "Verified against catch and procurement ledger"
                                                      },
                                                      "correlationId": "corr-mpeda-approve-0091"
                                                    }
                                                    """
                                    )
                            }
                    )
            )
            @Valid @RequestBody RecordAuditEventRequest request,
            HttpServletRequest http) {
        var result = service.record(request, http.getRemoteAddr());
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.event());
    }

    @Operation(
            summary = "Search audit events [🔒 MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER
                    + "Queries audit events with optional entity, actor, and UTC date-range filters, "
                    + "returning paginated results sorted newest-first (`eventTime DESC, id ASC`)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Paginated list of matching audit events",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = PageResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid pagination bounds (page < 0 or size not in 1..100), dateFrom > dateTo, or invalid UUID/date format",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — missing or invalid JWT Bearer token",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — MPEDA_OFFICER role required",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/events")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public PageResponse<AuditEventResponse> search(
            @Parameter(description = "[OPTIONAL] Filter by domain entity type (case-insensitive, normalized to uppercase, e.g., CATCH, LOT, PROCUREMENT, SHIPMENT, MPEDA_SUBMISSION).", example = "CATCH")
            @RequestParam(required = false) String entityType,
            @Parameter(description = "[OPTIONAL] Filter by affected entity UUID.", example = "f47ac10b-58cc-4372-a567-0e02b2c3d479")
            @RequestParam(required = false) UUID entityId,
            @Parameter(description = "[OPTIONAL] Filter by actor identity-service user UUID.", example = "a1b2c3d4-e5f6-4789-abcd-0123456789ef")
            @RequestParam(required = false) UUID actorId,
            @Parameter(description = "[OPTIONAL] Inclusive UTC start date (ISO yyyy-MM-dd).", example = "2026-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @Parameter(description = "[OPTIONAL] Inclusive UTC end date (ISO yyyy-MM-dd). Must not be earlier than dateFrom.", example = "2026-01-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @Parameter(description = "[OPTIONAL] Zero-based page index (>= 0). Default: 0.", example = "0", schema = @Schema(defaultValue = "0", minimum = "0"))
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "[OPTIONAL] Page size (1 to 100). Default: 20.", example = "20", schema = @Schema(defaultValue = "20", minimum = "1", maximum = "100"))
            @RequestParam(defaultValue = "20") int size) {
        if (page < 0) {
            throw new BadRequestException("page must be >= 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
        return service.search(entityType, entityId, actorId, dateFrom, dateTo, page, size);
    }

    /** Oldest first, at most 1000 events. */
    @Operation(
            summary = "Get chronological audit timeline for an entity [🔒 MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER
                    + "Retrieves the ordered audit trail (oldest first, capped at 1,000 events) for a specific "
                    + "domain entity identified by `entityType` and `entityId`."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Chronological list of audit events for the entity",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = AuditEventResponse.class)))),
            @ApiResponse(responseCode = "400", description = "Blank entityType or malformed entityId UUID",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — missing or invalid JWT Bearer token",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — MPEDA_OFFICER role required",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "No audit events found for the given entityType and entityId",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/entity/{entityType}/{entityId}")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public List<AuditEventResponse> timeline(
            @Parameter(description = "* [REQUIRED] Domain entity type (case-insensitive, normalized to uppercase, e.g., CATCH, LOT, PROCUREMENT, SHIPMENT, MPEDA_SUBMISSION).", required = true, example = "LOT")
            @PathVariable String entityType,
            @Parameter(description = "* [REQUIRED] UUID of the domain entity.", required = true, example = "f47ac10b-58cc-4372-a567-0e02b2c3d479")
            @PathVariable UUID entityId) {
        return service.timeline(entityType, entityId);
    }
}
