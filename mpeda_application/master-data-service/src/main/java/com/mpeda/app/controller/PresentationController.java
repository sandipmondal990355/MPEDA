package com.mpeda.app.controller;

import com.mpeda.app.dto.request.PresentationRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.PresentationResponse;
import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.security.SecurityRoles;
import com.mpeda.app.service.PresentationService;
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
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/presentations")
@RequiredArgsConstructor
@Tag(name = "Presentation Management", description = "Endpoints for managing fish presentation master data")
public class PresentationController {

    private final PresentationService presentationService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
            summary = "List presentations [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Retrieve a paginated list of presentations filtered by name and status."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Presentations retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid query parameter or sort field"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<PagedResponse<PresentationResponse>>> listPresentations(
            @Parameter(description = "Optional case-insensitive presentation name filter", example = "Whole")
            @RequestParam(required = false) String name,
            @Parameter(description = "Optional lifecycle status filter (ACTIVE, INACTIVE)", example = "ACTIVE")
            @RequestParam(required = false) GeneralStatus status,
            @Parameter(description = "Zero-based page index (default: 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (default: 20)", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Entity field name to sort by (default: presentationNo)", example = "presentationNo")
            @RequestParam(defaultValue = "presentationNo") String sortBy,
            @Parameter(description = "Sort direction: ASC or DESC (default: ASC)", example = "ASC", schema = @Schema(allowableValues = {"ASC", "DESC"}, defaultValue = "ASC"))
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.info("REST GET /api/v1/presentations - name='{}', status={}, page={}, size={}", name, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PagedResponse<PresentationResponse> response = presentationService.listPresentations(name, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Presentations retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
            summary = "Create presentation [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                    "Create a new presentation. `presentationNo` (PRSN-01, PRSN-02, ...) is generated automatically."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Fish presentation creation payload",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = PresentationRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Create Active Presentation",
                                    summary = "Create presentation with explicit ACTIVE status",
                                    value = """
                                    {
                                      "presentationName": "Whole",
                                      "status": "ACTIVE"
                                    }
                                    """
                            ),
                            @ExampleObject(
                                    name = "Create Presentation (Default Status)",
                                    summary = "Omit status to default to ACTIVE",
                                    value = """
                                    {
                                      "presentationName": "Gutted & Head-On"
                                    }
                                    """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Presentation created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Presentation with the same name already exists")
    })
    public ResponseEntity<ApiResponse<PresentationResponse>> createPresentation(@Valid @RequestBody PresentationRequest request) {
        log.info("REST POST /api/v1/presentations - Name: {}", request.getPresentationName());
        PresentationResponse response = presentationService.createPresentation(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Presentation created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
            summary = "Update presentation [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
            description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                    "Update the name or status of a presentation. The presentation number never changes."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Updated fish presentation payload",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = PresentationRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Rename Presentation",
                                    summary = "Update presentation name keeping status unchanged",
                                    value = """
                                    {
                                      "presentationName": "Whole Round",
                                      "status": "ACTIVE"
                                    }
                                    """
                            ),
                            @ExampleObject(
                                    name = "Deactivate Presentation",
                                    summary = "Set presentation status to INACTIVE",
                                    value = """
                                    {
                                      "presentationName": "Whole",
                                      "status": "INACTIVE"
                                    }
                                    """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Presentation updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Presentation not found with given UUID"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Another presentation with the same name already exists")
    })
    public ResponseEntity<ApiResponse<PresentationResponse>> updatePresentation(
            @Parameter(description = "UUID of the presentation to update", required = true, example = "9ba85f64-5717-4562-b3fc-2c963f66afa1")
            @PathVariable UUID id,
            @Valid @RequestBody PresentationRequest request) {

        log.info("REST PUT /api/v1/presentations/{} - Name: {}", id, request.getPresentationName());
        PresentationResponse response = presentationService.updatePresentation(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Presentation updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
            summary = "Get presentation by ID [🔒 ANY_STAKEHOLDER]",
            description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                    "Retrieve a single presentation by UUID."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Presentation fetched successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Presentation not found with given UUID")
    })
    public ResponseEntity<ApiResponse<PresentationResponse>> getPresentationById(
            @Parameter(description = "UUID of the presentation", required = true, example = "9ba85f64-5717-4562-b3fc-2c963f66afa1")
            @PathVariable UUID id) {
        log.info("REST GET /api/v1/presentations/{}", id);
        PresentationResponse response = presentationService.getPresentationById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Presentation fetched successfully"));
    }
}