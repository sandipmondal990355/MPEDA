package com.mpeda.app.controller;

import com.mpeda.app.dto.ReportResponse;
import com.mpeda.app.service.ReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import com.mpeda.app.security.SecurityRoles;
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
@Tag(name = "Reports")
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/traceability")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public ReportResponse traceability(
            @RequestParam(required = false) UUID lotId,
            @RequestParam(required = false) String format,
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return service.traceability(lotId, format, userId);
    }

    @GetMapping("/catch")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public ReportResponse catchReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) UUID vesselId,
            @RequestParam(required = false) UUID speciesId,
            @RequestParam(required = false) String format,
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return service.catchReport(dateFrom, dateTo, vesselId, speciesId, format, userId);
    }

    @GetMapping("/procurement")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public ReportResponse procurement(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) UUID buyerId,
            @RequestParam(required = false) UUID sellerId,
            @RequestParam(required = false) String format,
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return service.procurement(dateFrom, dateTo, buyerId, sellerId, format, userId);
    }

    @GetMapping("/transport")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public ReportResponse transport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) UUID plantId,
            @RequestParam(required = false) String format,
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return service.transport(dateFrom, dateTo, plantId, format, userId);
    }

    @GetMapping("/mpeda-submissions")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public ReportResponse mpedaSubmissions(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String format,
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return service.mpedaSubmissions(dateFrom, dateTo, status, format, userId);
    }

    @GetMapping("/quantity-balance")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public ReportResponse quantityBalance(
            @RequestParam(required = false) UUID sourceId,
            @RequestParam(required = false) UUID speciesId,
            @RequestParam(required = false) String format,
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return service.quantityBalance(sourceId, speciesId, format, userId);
    }
}
