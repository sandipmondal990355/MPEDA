package com.mpeda.app.controller;

import com.mpeda.app.dto.request.ExporterRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.ExporterResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.service.ExporterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.mpeda.app.security.SecurityRoles;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/exporters")
@RequiredArgsConstructor
@Tag(name = "Exporter Management", description = "Endpoints for managing exporter master data")
public class ExporterController {

    private final ExporterService exporterService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "List exporters [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve paginated list of exporters filtered by search term and status."
    )
    public ResponseEntity<ApiResponse<PagedResponse<ExporterResponse>>> listExporters(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) GeneralStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.info("REST GET /api/v1/exporters - search='{}', status={}, page={}, size={}", search, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PagedResponse<ExporterResponse> response = exporterService.listExporters(search, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Exporters retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_EXPORTER_WRITE)
    @Operation(
        summary = "Create exporter [🔒 EXPORTER_WRITE]",
        description = SecurityRoles.SWAGGER_EXPORTER_WRITE +
                      "Create a new exporter master record."
    )
    public ResponseEntity<ApiResponse<ExporterResponse>> createExporter(@Valid @RequestBody ExporterRequest request) {
        log.info("REST POST /api/v1/exporters - Code: {}", request.getCode());
        ExporterResponse response = exporterService.createExporter(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Exporter created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_EXPORTER_WRITE)
    @Operation(
        summary = "Update exporter [🔒 EXPORTER_WRITE]",
        description = SecurityRoles.SWAGGER_EXPORTER_WRITE +
                      "Update an existing exporter master record by ID."
    )
    public ResponseEntity<ApiResponse<ExporterResponse>> updateExporter(
            @PathVariable UUID id,
            @Valid @RequestBody ExporterRequest request) {

        log.info("REST PUT /api/v1/exporters/{} - Code: {}", id, request.getCode());
        ExporterResponse response = exporterService.updateExporter(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Exporter updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get exporter by ID [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve single exporter details by UUID."
    )
    public ResponseEntity<ApiResponse<ExporterResponse>> getExporterById(@PathVariable UUID id) {
        log.info("REST GET /api/v1/exporters/{}", id);
        ExporterResponse response = exporterService.getExporterById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Exporter details fetched successfully"));
    }
}
