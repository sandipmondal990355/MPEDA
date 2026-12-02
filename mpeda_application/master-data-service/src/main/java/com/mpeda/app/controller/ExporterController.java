package com.mpeda.app.controller;

import com.mpeda.app.dto.request.ExporterRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.ExporterResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.service.ExporterService;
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
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Exporters retrieved successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid query parameter or sort field"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<PagedResponse<ExporterResponse>>> listExporters(
            @Parameter(description = "Optional search keyword matching exporter code, name, or license number", example = "Bay Bengal")
            @RequestParam(required = false) String search,
            @Parameter(description = "Optional lifecycle status filter (ACTIVE, INACTIVE)", example = "ACTIVE")
            @RequestParam(required = false) GeneralStatus status,
            @Parameter(description = "Zero-based page index (default: 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (default: 20)", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Entity field name to sort by (default: name)", example = "name")
            @RequestParam(defaultValue = "name") String sortBy,
            @Parameter(description = "Sort direction: ASC or DESC (default: ASC)", example = "ASC", schema = @Schema(allowableValues = {"ASC", "DESC"}, defaultValue = "ASC"))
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
                      "Create a new exporter master record. `code`, `name`, and `status` are required."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Exporter master record creation payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = ExporterRequest.class),
            examples = {
                @ExampleObject(
                    name = "Create Active Exporter",
                    summary = "Full active exporter payload",
                    value = """
                    {
                      "code": "EXP-IND-2026-0042",
                      "name": "Bay Bengal Marine Exports Pvt Ltd",
                      "licenseNo": "MPEDA/EXP/2026/8941",
                      "address": "Plot 12, Fisheries Harbour Road, Kochi, Kerala - 682005",
                      "status": "ACTIVE"
                    }
                    """
                ),
                @ExampleObject(
                    name = "Create Minimal Exporter",
                    summary = "Required fields only",
                    value = """
                    {
                      "code": "EXP-IND-2026-0043",
                      "name": "Malabar Seafood Exports",
                      "status": "ACTIVE"
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Exporter created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, MPEDA_OFFICER, OPERATOR, or EXPORTER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Exporter with the same code already exists")
    })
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
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Updated exporter master record payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = ExporterRequest.class),
            examples = {
                @ExampleObject(
                    name = "Update Exporter Details",
                    summary = "Update exporter details with ACTIVE status",
                    value = """
                    {
                      "code": "EXP-IND-2026-0042",
                      "name": "Bay Bengal Marine Exports Pvt Ltd",
                      "licenseNo": "MPEDA/EXP/2026/8941-R1",
                      "address": "Plot 14, Fisheries Harbour Road, Kochi, Kerala - 682005",
                      "status": "ACTIVE"
                    }
                    """
                ),
                @ExampleObject(
                    name = "Deactivate Exporter",
                    summary = "Mark exporter as INACTIVE",
                    value = """
                    {
                      "code": "EXP-IND-2026-0042",
                      "name": "Bay Bengal Marine Exports Pvt Ltd",
                      "licenseNo": "MPEDA/EXP/2026/8941",
                      "address": "Plot 12, Fisheries Harbour Road, Kochi, Kerala - 682005",
                      "status": "INACTIVE"
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Exporter updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, MPEDA_OFFICER, OPERATOR, or EXPORTER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Exporter not found with given UUID"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Another exporter with the same code already exists")
    })
    public ResponseEntity<ApiResponse<ExporterResponse>> updateExporter(
            @Parameter(description = "UUID of the exporter to update", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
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
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Exporter details fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Exporter not found with given UUID")
    })
    public ResponseEntity<ApiResponse<ExporterResponse>> getExporterById(
            @Parameter(description = "UUID of the exporter", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
            @PathVariable UUID id) {
        log.info("REST GET /api/v1/exporters/{}", id);
        ExporterResponse response = exporterService.getExporterById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Exporter details fetched successfully"));
    }
}
