package com.mpeda.app.controller;

import com.mpeda.app.dto.request.SpeciesRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.SpeciesResponse;
import com.mpeda.app.service.SpeciesService;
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
@RequestMapping("/api/v1/species")
@RequiredArgsConstructor
@Tag(name = "Species Management", description = "Endpoints for managing FAO fish species master data")
public class SpeciesController {

    private final SpeciesService speciesService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Search species [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve paginated list of species filtered by search term (FAO code, common name, or scientific name) and active status."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Species retrieved successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid query parameter or sort field"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<PagedResponse<SpeciesResponse>>> searchSpecies(
            @Parameter(description = "Optional search keyword matching FAO code, common name, or scientific name", example = "Yellowfin")
            @RequestParam(required = false) String search,
            @Parameter(description = "Optional active flag filter (true = active only, false = inactive only)", example = "true")
            @RequestParam(required = false) Boolean status,
            @Parameter(description = "Zero-based page index (default: 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (default: 20)", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Entity field name to sort by (default: commonName)", example = "commonName")
            @RequestParam(defaultValue = "commonName") String sortBy,
            @Parameter(description = "Sort direction: ASC or DESC (default: ASC)", example = "ASC", schema = @Schema(allowableValues = {"ASC", "DESC"}, defaultValue = "ASC"))
            @RequestParam(defaultValue = "ASC") String sortDir) {
        
        log.info("REST GET /api/v1/species - search='{}', status={}, page={}, size={}", search, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        
        PagedResponse<SpeciesResponse> response = speciesService.searchSpecies(search, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Species retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Create species [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Create a new species entry with unique FAO 3-alpha code. All fields (`faocode`, `commonName`, `scientificName`, `active`) are required."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "FAO fish species creation payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = SpeciesRequest.class),
            examples = {
                @ExampleObject(
                    name = "Yellowfin Tuna (YFT)",
                    summary = "Create Yellowfin Tuna species",
                    value = """
                    {
                      "faocode": "YFT",
                      "commonName": "Yellowfin Tuna",
                      "scientificName": "Thunnus albacares",
                      "active": true
                    }
                    """
                ),
                @ExampleObject(
                    name = "Indian White Prawn (PNI)",
                    summary = "Create Indian White Prawn species",
                    value = """
                    {
                      "faocode": "PNI",
                      "commonName": "Indian White Prawn",
                      "scientificName": "Penaeus indicus",
                      "active": true
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Species created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Species with the same FAO code already exists")
    })
    public ResponseEntity<ApiResponse<SpeciesResponse>> createSpecies(@Valid @RequestBody SpeciesRequest request) {
        log.info("REST POST /api/v1/species - FAO Code: {}", request.getFaocode());
        SpeciesResponse response = speciesService.createSpecies(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Species created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Update species [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Update an existing species entry by unique ID."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Updated FAO fish species payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = SpeciesRequest.class),
            examples = {
                @ExampleObject(
                    name = "Update Species",
                    summary = "Update species names or active flag",
                    value = """
                    {
                      "faocode": "YFT",
                      "commonName": "Yellowfin Tuna",
                      "scientificName": "Thunnus albacares",
                      "active": true
                    }
                    """
                ),
                @ExampleObject(
                    name = "Deactivate Species",
                    summary = "Mark species inactive for trade operations",
                    value = """
                    {
                      "faocode": "YFT",
                      "commonName": "Yellowfin Tuna",
                      "scientificName": "Thunnus albacares",
                      "active": false
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Species updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Species not found with given UUID"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Another species with the same FAO code already exists")
    })
    public ResponseEntity<ApiResponse<SpeciesResponse>> updateSpecies(
            @Parameter(description = "UUID of the species to update", required = true, example = "5ea85f64-5717-4562-b3fc-2c963f66afa4")
            @PathVariable UUID id,
            @Valid @RequestBody SpeciesRequest request) {
        
        log.info("REST PUT /api/v1/species/{} - FAO Code: {}", id, request.getFaocode());
        SpeciesResponse response = speciesService.updateSpecies(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Species updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get species by ID [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve single species details by UUID."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Species details fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Species not found with given UUID")
    })
    public ResponseEntity<ApiResponse<SpeciesResponse>> getSpeciesById(
            @Parameter(description = "UUID of the species", required = true, example = "5ea85f64-5717-4562-b3fc-2c963f66afa4")
            @PathVariable UUID id) {
        log.info("REST GET /api/v1/species/{}", id);
        SpeciesResponse response = speciesService.getSpeciesById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Species details fetched successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_MPEDA_OFFICER)
    @Operation(
        summary = "Delete species [🔒 SUPER_ADMIN, ADMIN, MPEDA_OFFICER]",
        description = SecurityRoles.SWAGGER_MPEDA_OFFICER +
                      "Delete a species entry by ID."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Species deleted successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Requires SUPER_ADMIN, ADMIN, or MPEDA_OFFICER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Species not found with given UUID")
    })
    public ResponseEntity<ApiResponse<Void>> deleteSpecies(
            @Parameter(description = "UUID of the species to delete", required = true, example = "5ea85f64-5717-4562-b3fc-2c963f66afa4")
            @PathVariable UUID id) {
        log.info("REST DELETE /api/v1/species/{}", id);
        speciesService.deleteSpecies(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Species deleted successfully"));
    }
}
