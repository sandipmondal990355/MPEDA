package com.mpeda.app.controller;

import com.mpeda.app.dto.AuditEventResponse;
import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.RecordAuditEventRequest;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.service.AuditEventService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.mpeda.app.security.SecurityRoles;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit")
@Tag(name = "Audit")
public class AuditController {

    private static final int MAX_PAGE_SIZE = 100;

    private final AuditEventService service;

    public AuditController(AuditEventService service) {
        this.service = service;
    }

    /** 201 when stored, 200 when the same correlationId+action+entity was already recorded (idempotent replay). */
    @PostMapping("/events")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    public ResponseEntity<AuditEventResponse> record(@Valid @RequestBody RecordAuditEventRequest request,
                                                     HttpServletRequest http) {
        var result = service.record(request, http.getRemoteAddr());
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.event());
    }

    @GetMapping("/events")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public PageResponse<AuditEventResponse> search(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) UUID entityId,
            @RequestParam(required = false) UUID actorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(defaultValue = "0") int page,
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
    @GetMapping("/entity/{entityType}/{entityId}")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    public List<AuditEventResponse> timeline(@PathVariable String entityType, @PathVariable UUID entityId) {
        return service.timeline(entityType, entityId);
    }
}
