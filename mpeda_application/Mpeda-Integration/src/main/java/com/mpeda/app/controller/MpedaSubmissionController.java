package com.mpeda.app.controller;

import com.mpeda.app.dto.CreateSubmissionRequest;
import com.mpeda.app.dto.ErrorResponse;
import com.mpeda.app.dto.ExternalStatusResponse;
import com.mpeda.app.dto.HealthResponse;
import com.mpeda.app.dto.ReconciliationRequest;
import com.mpeda.app.dto.ReconciliationResponse;
import com.mpeda.app.dto.SubmissionAttemptPage;
import com.mpeda.app.dto.SubmissionResponse;
import com.mpeda.app.dto.WebhookRequest;
import com.mpeda.app.dto.WebhookResponse;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.MpedaSubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(
        name = "MPEDA Integration & Submissions",
        description = "Endpoints for creating, submitting, retrying, tracking, and reconciling MPEDA regulatory portal submissions, checking endpoint health, and handling inbound MPEDA callbacks."
)
public class MpedaSubmissionController {

    private final MpedaSubmissionService service;

    // 1. Create MPEDA submission job
    @Operation(
            summary = "Create MPEDA submission job [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Creates a new MPEDA submission job in `CREATED` status along with its initial JSON payload reference and SHA-256 checksum. " +
                    "Idempotent on `idempotencyKey`: repeating the same `entityType` and `entityId` returns the existing submission; " +
                    "reusing the key for a different entity returns `409 Conflict`."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Payload specifying the source domain entity, payload URI reference, and idempotency key",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CreateSubmissionRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Catch Certificate Submission",
                                    summary = "Create submission for a Catch Certificate",
                                    value = """
                                            {
                                              "entityType": "CATCH_CERTIFICATE",
                                              "entityId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                                              "payloadReference": "s3://mpeda-submissions/2026/04/catch-cert-3fa85f64.json",
                                              "idempotencyKey": "catch-cert-3fa85f64-v1"
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Export Consignment Submission",
                                    summary = "Create submission for an Export Consignment",
                                    value = """
                                            {
                                              "entityType": "EXPORT_CONSIGNMENT",
                                              "entityId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
                                              "payloadReference": "s3://mpeda-submissions/2026/04/export-7c9e6679.json",
                                              "idempotencyKey": "export-7c9e6679-v1"
                                            }
                                            """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Submission job created (or existing idempotent submission returned)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = SubmissionResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation failed or malformed request body",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — Missing or invalid Bearer JWT token",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — Insufficient privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflict — Idempotency key already used for a different entity",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/submissions")
    public ResponseEntity<SubmissionResponse> create(@Valid @RequestBody CreateSubmissionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    // 2. Submit to MPEDA portal
    @Operation(
            summary = "Submit job to MPEDA portal [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Transmits a submission in `CREATED`, `QUEUED`, or `RETRYING` status to the active `MPEDA_SUBMIT` external endpoint. " +
                    "Idempotent if already `SUBMITTED` or `ACKNOWLEDGED`. Returns `409 Conflict` if in `FAILED` or `REJECTED` status (use `/retry` for `FAILED`)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "202", description = "Submission accepted by the MPEDA portal (or already SUBMITTED/ACKNOWLEDGED)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = SubmissionResponse.class))),
            @ApiResponse(responseCode = "400", description = "Malformed submission UUID",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — Missing or invalid Bearer JWT token",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — Insufficient privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Submission not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflict — Submission status does not allow submit or payload is missing",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "502", description = "Bad Gateway — MPEDA portal unavailable, rejected payload, or endpoint not configured",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/submissions/{id}/submit")
    public ResponseEntity<SubmissionResponse> submit(
            @Parameter(description = "UUID of the submission job to transmit", required = true, example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
            @PathVariable UUID id) {
        return ResponseEntity.accepted().body(service.submit(id));
    }

    // 3. Get submission
    @Operation(
            summary = "Get submission by ID [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Retrieves the current state, external reference, and last error details for an MPEDA submission job."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Submission details retrieved successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = SubmissionResponse.class))),
            @ApiResponse(responseCode = "400", description = "Malformed submission UUID",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — Missing or invalid Bearer JWT token",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — Insufficient privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Submission not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/submissions/{id}")
    public ResponseEntity<SubmissionResponse> get(
            @Parameter(description = "UUID of the submission job", required = true, example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
            @PathVariable UUID id) {
        return ResponseEntity.ok(service.get(id));
    }

    // 4. List submission attempts
    @Operation(
            summary = "List submission transmission attempts [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Fetches a paginated history of outbound MPEDA portal transmission attempts for a submission, ordered by `attemptNo` descending."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Paginated submission attempts retrieved successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = SubmissionAttemptPage.class))),
            @ApiResponse(responseCode = "400", description = "Invalid UUID or pagination parameters (page >= 0, 1 <= size <= 100)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — Missing or invalid Bearer JWT token",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — Insufficient privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Submission not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/submissions/{id}/attempts")
    public ResponseEntity<SubmissionAttemptPage> attempts(
            @Parameter(description = "UUID of the submission job", required = true, example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
            @PathVariable UUID id,
            @Parameter(description = "Zero-based page index (minimum: 0)", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Number of records per page (minimum: 1, maximum: 100)", example = "20")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(service.listAttempts(id, page, size));
    }

    // 5. Get external status
    @Operation(
            summary = "Get external MPEDA submission status [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Returns the submission's local lifecycle status alongside the most recent external status callback received from the MPEDA portal."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "External status retrieved successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ExternalStatusResponse.class))),
            @ApiResponse(responseCode = "400", description = "Malformed submission UUID",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — Missing or invalid Bearer JWT token",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — Insufficient privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Submission not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/submissions/{id}/status")
    public ResponseEntity<ExternalStatusResponse> status(
            @Parameter(description = "UUID of the submission job", required = true, example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
            @PathVariable UUID id) {
        return ResponseEntity.ok(service.getExternalStatus(id));
    }

    // 6. Retry failed submission
    @Operation(
            summary = "Retry a failed submission [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Transitions a `FAILED` submission to `RETRYING` and re-attempts transmission to the MPEDA portal. " +
                    "Idempotent if the submission is already `RETRYING`, `SUBMITTED`, or `ACKNOWLEDGED`. " +
                    "Returns `409 Conflict` for other statuses (such as `CREATED`, `QUEUED`, or `REJECTED`)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "202", description = "Retry accepted by MPEDA portal (or already RETRYING/SUBMITTED/ACKNOWLEDGED)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = SubmissionResponse.class))),
            @ApiResponse(responseCode = "400", description = "Malformed submission UUID",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — Missing or invalid Bearer JWT token",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — Insufficient privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Submission not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflict — Only FAILED submissions can be retried, or payload is missing",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "502", description = "Bad Gateway — MPEDA portal unavailable, rejected retry, or endpoint not configured",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/submissions/{id}/retry")
    public ResponseEntity<SubmissionResponse> retry(
            @Parameter(description = "UUID of the failed submission job to retry", required = true, example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
            @PathVariable UUID id) {
        return ResponseEntity.accepted().body(service.retry(id));
    }

    // 7. Reconcile local vs MPEDA status
    @Operation(
            summary = "Reconcile local vs MPEDA statuses [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Compares local submission statuses against the latest external MPEDA status history for all submissions " +
                    "with a non-null `externalReference` created within `[dateFrom, dateTo]`, persists an audit reconciliation record, " +
                    "and returns detected mismatches. Validates that `dateFrom` is not after `dateTo`."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Date-time window for status reconciliation",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ReconciliationRequest.class),
                    examples = @ExampleObject(
                            name = "Monthly Reconciliation Window",
                            summary = "Reconcile submissions created in April 2026",
                            value = """
                                    {
                                      "dateFrom": "2026-04-01T00:00:00Z",
                                      "dateTo": "2026-04-30T23:59:59Z"
                                    }
                                    """
                    )
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reconciliation completed successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ReconciliationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid date range (dateFrom after dateTo) or missing required fields",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — Missing or invalid Bearer JWT token",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — Insufficient privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/reconciliation")
    public ResponseEntity<ReconciliationResponse> reconcile(@Valid @RequestBody ReconciliationRequest request) {
        return ResponseEntity.ok(service.reconcile(request));
    }

    // 8. Integration health (200 when UP, 503 when DOWN)
    @Operation(
            summary = "Check MPEDA integration health [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Evaluates whether active MPEDA integration endpoints are configured in the database. " +
                    "Returns HTTP `200 OK` with status `UP` when at least one active endpoint exists, or HTTP `503 Service Unavailable` with status `DOWN` otherwise."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Integration UP — One or more active MPEDA endpoints configured",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = HealthResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — Missing or invalid Bearer JWT token",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — Insufficient privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Service Unavailable — Integration DOWN (no active MPEDA integration endpoint)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = HealthResponse.class)))
    })
    @GetMapping("/integration/health")
    public ResponseEntity<HealthResponse> health() {
        HealthResponse health = service.health();
        HttpStatus status = "UP".equals(health.getStatus()) ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(health);
    }

    // 9. Receive MPEDA callback
    @Operation(
            summary = "Receive MPEDA status webhook callback [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Processes inbound asynchronous status updates from the MPEDA portal matched by `externalReference`. " +
                    "Records external status history and updates the local `SubmissionStatus` when the external status maps to a known state " +
                    "(`ACKNOWLEDGED`/`ACCEPTED`/`APPROVED`/`PROCESSED` -> `ACKNOWLEDGED`; `REJECTED`/`DECLINED` -> `REJECTED`; " +
                    "`RECEIVED`/`SUBMITTED`/`PENDING`/`IN_PROGRESS` -> `SUBMITTED`). Duplicate replayed callbacks are handled idempotently."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Callback payload sent by the external MPEDA portal",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = WebhookRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Acknowledged Callback",
                                    summary = "MPEDA approves/acknowledges the submission",
                                    value = """
                                            {
                                              "externalReference": "MPEDA-EXT-2026-000482",
                                              "status": "ACKNOWLEDGED",
                                              "message": "Catch certificate validated and approved by MPEDA officer"
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Rejected Callback",
                                    summary = "MPEDA rejects the submission with reason",
                                    value = """
                                            {
                                              "externalReference": "MPEDA-EXT-2026-000482",
                                              "status": "REJECTED",
                                              "message": "Vessel registration license number mismatch in payload"
                                            }
                                            """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Webhook callback processed (or idempotent replay acknowledged)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = WebhookResponse.class))),
            @ApiResponse(responseCode = "400", description = "Unknown externalReference or validation failed",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — Missing or invalid Bearer JWT token",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — Insufficient privileges",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/webhooks/mpeda")
    public ResponseEntity<WebhookResponse> webhook(@Valid @RequestBody WebhookRequest request) {
        return ResponseEntity.ok(service.handleWebhook(request));
    }
}