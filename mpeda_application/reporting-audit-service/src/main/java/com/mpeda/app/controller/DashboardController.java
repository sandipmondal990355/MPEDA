package com.mpeda.app.controller;

import com.mpeda.app.dto.ApiError;
import com.mpeda.app.dto.DashboardSummary;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.DashboardService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard", description = "Executive operational, audit activity, and regulatory compliance summary metrics.")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @Operation(
            summary = "Get dashboard summary metrics [🔒 MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER
                    + "Computes live operational, audit, and compliance metrics over an inclusive UTC date window.\n\n"
                    + "When both `dateFrom` and `dateTo` are omitted, defaults to the last 30 days (UTC: today minus 29 days "
                    + "through today) and saves/replaces today's daily snapshot in `dashboard_snapshots`."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Dashboard metrics computed successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = DashboardSummary.class))),
            @ApiResponse(responseCode = "400", description = "Invalid date format (expected yyyy-MM-dd) or dateFrom is after dateTo",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized — missing or invalid JWT Bearer token",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — MPEDA_OFFICER role required",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/summary")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public DashboardSummary summary(
            @Parameter(description = "[OPTIONAL] Inclusive UTC start date (ISO yyyy-MM-dd). Defaults to 29 days before dateTo.", example = "2026-03-17")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @Parameter(description = "[OPTIONAL] Inclusive UTC end date (ISO yyyy-MM-dd). Defaults to today (UTC). Must not precede dateFrom.", example = "2026-04-15")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return service.summary(dateFrom, dateTo);
    }
}
