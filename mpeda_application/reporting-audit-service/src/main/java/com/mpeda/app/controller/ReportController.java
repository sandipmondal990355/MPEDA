package com.mpeda.app.controller;

import com.mpeda.app.dto.ApiError;
import com.mpeda.app.dto.ReportFormat;
import com.mpeda.app.dto.ReportResponse;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Optional header {@code X-User-Id} (uuid) is stored as report_runs.requested_by; without it a zero UUID is used.
 * format = JSON (default) or CSV.
 */
@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports", description = "Regulatory and operational reports (Traceability, Catch, Procurement, Transport, MPEDA Submissions, Quantity Balance). Each execution is tracked in report_runs and supports JSON or CSV payload rendering.")
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @Operation(
            summary = "Generate Lot Traceability Report [🔒 MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER
                    + "Builds a full end-to-end traceability report for a lot (`TRACEABILITY`), combining the latest "
                    + "stored traceability snapshot (when available) with the lot's chronological audit timeline.\n\n"
                    + "When `format=JSON` (default), `rows` is populated; when `format=CSV`, `csv` holds the RFC-4180 "
                    + "CSV string and `rows` is omitted. Results are capped at 10,000 rows (`truncated=true` if exceeded)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Traceability report generated successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ReportResponse.class))),
            @ApiResponse(responseCode = "400", description = "lotId is missing/invalid or unsupported format (supported: JSON, CSV)",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — missing or invalid JWT Bearer token",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — MPEDA_OFFICER role required",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "No traceability snapshot or audit events found for the lot, or TRACEABILITY report definition is missing/inactive",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/traceability")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public ReportResponse traceability(
            @Parameter(description = "* [REQUIRED] UUID of the lot to trace (HTTP 400 if omitted).", required = true, example = "f47ac10b-58cc-4372-a567-0e02b2c3d479")
            @RequestParam(required = false) UUID lotId,
            @Parameter(description = "[OPTIONAL] Output format. Blank or omitted defaults to JSON. Allowed values: JSON, CSV.",
                    schema = @Schema(implementation = ReportFormat.class, defaultValue = "JSON"), example = "JSON")
            @RequestParam(required = false) String format,
            @Parameter(description = "[OPTIONAL] Requesting user UUID recorded in `report_runs.requested_by`. Defaults to zero UUID (`00000000-0000-0000-0000-000000000000`) if omitted.",
                    example = "a1b2c3d4-e5f6-4789-abcd-0123456789ef")
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return service.traceability(lotId, format, userId);
    }

    @Operation(
            summary = "Generate Catch Summary Report [🔒 MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER
                    + "Generates a catch landing report (`CATCH`) over a mandatory UTC date range with optional "
                    + "vessel and species filters, including total quantity and breakdown by species.\n\n"
                    + "When `format=JSON` (default), `rows` is populated; when `format=CSV`, `csv` holds the CSV string "
                    + "and `rows` is omitted. Results are capped at 10,000 rows (`truncated=true` if exceeded)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Catch report generated successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ReportResponse.class))),
            @ApiResponse(responseCode = "400", description = "dateFrom/dateTo missing, dateFrom > dateTo, invalid UUID/date format, or unsupported format",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — missing or invalid JWT Bearer token",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — MPEDA_OFFICER role required",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "CATCH report definition is missing or inactive",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/catch")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public ReportResponse catchReport(
            @Parameter(description = "* [REQUIRED] Inclusive UTC start date (ISO yyyy-MM-dd; HTTP 400 if omitted).", required = true, example = "2026-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @Parameter(description = "* [REQUIRED] Inclusive UTC end date (ISO yyyy-MM-dd; HTTP 400 if omitted or before dateFrom).", required = true, example = "2026-01-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @Parameter(description = "[OPTIONAL] Filter by fishing vessel UUID.", example = "11111111-2222-3333-4444-555555555555")
            @RequestParam(required = false) UUID vesselId,
            @Parameter(description = "[OPTIONAL] Filter by marine species UUID.", example = "66666666-7777-8888-9999-000000000000")
            @RequestParam(required = false) UUID speciesId,
            @Parameter(description = "[OPTIONAL] Output format. Blank or omitted defaults to JSON. Allowed values: JSON, CSV.",
                    schema = @Schema(implementation = ReportFormat.class, defaultValue = "JSON"), example = "JSON")
            @RequestParam(required = false) String format,
            @Parameter(description = "[OPTIONAL] Requesting user UUID recorded in `report_runs.requested_by`. Defaults to zero UUID if omitted.",
                    example = "a1b2c3d4-e5f6-4789-abcd-0123456789ef")
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return service.catchReport(dateFrom, dateTo, vesselId, speciesId, format, userId);
    }

    @Operation(
            summary = "Generate Procurement Report [🔒 MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER
                    + "Generates a procurement transaction report (`PROCUREMENT`) over a mandatory UTC date range "
                    + "with optional buyer and seller filters, summarizing total quantity and monetary amount.\n\n"
                    + "When `format=JSON` (default), `rows` is populated; when `format=CSV`, `csv` holds the CSV string "
                    + "and `rows` is omitted. Results are capped at 10,000 rows (`truncated=true` if exceeded)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Procurement report generated successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ReportResponse.class))),
            @ApiResponse(responseCode = "400", description = "dateFrom/dateTo missing, dateFrom > dateTo, invalid UUID/date format, or unsupported format",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — missing or invalid JWT Bearer token",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — MPEDA_OFFICER role required",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "PROCUREMENT report definition is missing or inactive",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/procurement")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public ReportResponse procurement(
            @Parameter(description = "* [REQUIRED] Inclusive UTC start date (ISO yyyy-MM-dd; HTTP 400 if omitted).", required = true, example = "2026-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @Parameter(description = "* [REQUIRED] Inclusive UTC end date (ISO yyyy-MM-dd; HTTP 400 if omitted or before dateFrom).", required = true, example = "2026-01-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @Parameter(description = "[OPTIONAL] Filter by buyer stakeholder UUID.", example = "22222222-3333-4444-5555-666666666666")
            @RequestParam(required = false) UUID buyerId,
            @Parameter(description = "[OPTIONAL] Filter by seller stakeholder UUID.", example = "33333333-4444-5555-6666-777777777777")
            @RequestParam(required = false) UUID sellerId,
            @Parameter(description = "[OPTIONAL] Output format. Blank or omitted defaults to JSON. Allowed values: JSON, CSV.",
                    schema = @Schema(implementation = ReportFormat.class, defaultValue = "JSON"), example = "JSON")
            @RequestParam(required = false) String format,
            @Parameter(description = "[OPTIONAL] Requesting user UUID recorded in `report_runs.requested_by`. Defaults to zero UUID if omitted.",
                    example = "a1b2c3d4-e5f6-4789-abcd-0123456789ef")
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return service.procurement(dateFrom, dateTo, buyerId, sellerId, format, userId);
    }

    @Operation(
            summary = "Generate Transport & Shipment Report [🔒 MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER
                    + "Generates a cold-chain transport and shipment event report (`TRANSPORT`) over a mandatory UTC "
                    + "date range with an optional processing plant filter, including event counts grouped by action.\n\n"
                    + "When `format=JSON` (default), `rows` is populated; when `format=CSV`, `csv` holds the CSV string "
                    + "and `rows` is omitted. Results are capped at 10,000 rows (`truncated=true` if exceeded)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Transport report generated successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ReportResponse.class))),
            @ApiResponse(responseCode = "400", description = "dateFrom/dateTo missing, dateFrom > dateTo, invalid UUID/date format, or unsupported format",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — missing or invalid JWT Bearer token",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — MPEDA_OFFICER role required",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "TRANSPORT report definition is missing or inactive",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/transport")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public ReportResponse transport(
            @Parameter(description = "* [REQUIRED] Inclusive UTC start date (ISO yyyy-MM-dd; HTTP 400 if omitted).", required = true, example = "2026-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @Parameter(description = "* [REQUIRED] Inclusive UTC end date (ISO yyyy-MM-dd; HTTP 400 if omitted or before dateFrom).", required = true, example = "2026-01-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @Parameter(description = "[OPTIONAL] Filter by destination processing plant UUID.", example = "44444444-5555-6666-7777-888888888888")
            @RequestParam(required = false) UUID plantId,
            @Parameter(description = "[OPTIONAL] Output format. Blank or omitted defaults to JSON. Allowed values: JSON, CSV.",
                    schema = @Schema(implementation = ReportFormat.class, defaultValue = "JSON"), example = "JSON")
            @RequestParam(required = false) String format,
            @Parameter(description = "[OPTIONAL] Requesting user UUID recorded in `report_runs.requested_by`. Defaults to zero UUID if omitted.",
                    example = "a1b2c3d4-e5f6-4789-abcd-0123456789ef")
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return service.transport(dateFrom, dateTo, plantId, format, userId);
    }

    @Operation(
            summary = "Generate MPEDA Submissions Report [🔒 MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER
                    + "Generates a regulatory MPEDA submission status report (`MPEDA_SUBMISSIONS`) over a mandatory "
                    + "UTC date range with an optional submission status filter.\n\n"
                    + "When `format=JSON` (default), `rows` is populated; when `format=CSV`, `csv` holds the CSV string "
                    + "and `rows` is omitted. Results are capped at 10,000 rows (`truncated=true` if exceeded)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "MPEDA submissions report generated successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ReportResponse.class))),
            @ApiResponse(responseCode = "400", description = "dateFrom/dateTo missing, dateFrom > dateTo, invalid date format, or unsupported format",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — missing or invalid JWT Bearer token",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — MPEDA_OFFICER role required",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "MPEDA_SUBMISSIONS report definition is missing or inactive",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/mpeda-submissions")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public ReportResponse mpedaSubmissions(
            @Parameter(description = "* [REQUIRED] Inclusive UTC start date (ISO yyyy-MM-dd; HTTP 400 if omitted).", required = true, example = "2026-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @Parameter(description = "* [REQUIRED] Inclusive UTC end date (ISO yyyy-MM-dd; HTTP 400 if omitted or before dateFrom).", required = true, example = "2026-01-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @Parameter(description = "[OPTIONAL] Filter by submission status (case-insensitive, normalized to uppercase, e.g., SUBMITTED, APPROVED, REJECTED).", example = "APPROVED")
            @RequestParam(required = false) String status,
            @Parameter(description = "[OPTIONAL] Output format. Blank or omitted defaults to JSON. Allowed values: JSON, CSV.",
                    schema = @Schema(implementation = ReportFormat.class, defaultValue = "JSON"), example = "JSON")
            @RequestParam(required = false) String format,
            @Parameter(description = "[OPTIONAL] Requesting user UUID recorded in `report_runs.requested_by`. Defaults to zero UUID if omitted.",
                    example = "a1b2c3d4-e5f6-4789-abcd-0123456789ef")
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return service.mpedaSubmissions(dateFrom, dateTo, status, format, userId);
    }

    @Operation(
            summary = "Generate Quantity Balance Report [🔒 MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER
                    + "Generates a mass-balance ledger report (`QUANTITY_BALANCE`) aggregating total credits, "
                    + "total debits, and remaining balance grouped by source and species.\n\n"
                    + "When `format=JSON` (default), `rows` is populated; when `format=CSV`, `csv` holds the CSV string "
                    + "and `rows` is omitted. Results are capped at 10,000 rows (`truncated=true` if exceeded)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Quantity balance report generated successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ReportResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format or unsupported format (supported: JSON, CSV)",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — missing or invalid JWT Bearer token",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — MPEDA_OFFICER role required",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "QUANTITY_BALANCE report definition is missing or inactive",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/quantity-balance")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public ReportResponse quantityBalance(
            @Parameter(description = "[OPTIONAL] Filter by source lot/catch UUID.", example = "55555555-6666-7777-8888-999999999999")
            @RequestParam(required = false) UUID sourceId,
            @Parameter(description = "[OPTIONAL] Filter by marine species UUID.", example = "66666666-7777-8888-9999-000000000000")
            @RequestParam(required = false) UUID speciesId,
            @Parameter(description = "[OPTIONAL] Output format. Blank or omitted defaults to JSON. Allowed values: JSON, CSV.",
                    schema = @Schema(implementation = ReportFormat.class, defaultValue = "JSON"), example = "JSON")
            @RequestParam(required = false) String format,
            @Parameter(description = "[OPTIONAL] Requesting user UUID recorded in `report_runs.requested_by`. Defaults to zero UUID if omitted.",
                    example = "a1b2c3d4-e5f6-4789-abcd-0123456789ef")
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return service.quantityBalance(sourceId, speciesId, format, userId);
    }
}
