package com.mpeda.app.controller;

import com.mpeda.app.dto.request.VehicleRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.VehicleResponse;
import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.service.VehicleService;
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
@RequestMapping("/api/v1/vehicles")
@RequiredArgsConstructor
@Tag(name = "Vehicle Management", description = "Endpoints for managing transport vehicle master data")
public class VehicleController {

    private final VehicleService vehicleService;

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "List vehicles [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve paginated list of vehicles filtered by registration number, vehicle type, and status."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Vehicles retrieved successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid query parameter or sort field"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges")
    })
    public ResponseEntity<ApiResponse<PagedResponse<VehicleResponse>>> listVehicles(
            @Parameter(description = "Optional partial/full vehicle registration number filter", example = "KL-07")
            @RequestParam(required = false) String registrationNo,
            @Parameter(description = "Optional vehicle type filter (e.g., INSULATED_VAN, REFRIGERATED_TRUCK, REEFER_CONTAINER)", example = "REFRIGERATED_TRUCK")
            @RequestParam(required = false) String type,
            @Parameter(description = "Optional lifecycle status filter (ACTIVE, INACTIVE)", example = "ACTIVE")
            @RequestParam(required = false) GeneralStatus status,
            @Parameter(description = "Zero-based page index (default: 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (default: 20)", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Entity field name to sort by (default: registrationNo)", example = "registrationNo")
            @RequestParam(defaultValue = "registrationNo") String sortBy,
            @Parameter(description = "Sort direction: ASC or DESC (default: ASC)", example = "ASC", schema = @Schema(allowableValues = {"ASC", "DESC"}, defaultValue = "ASC"))
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.info("REST GET /api/v1/vehicles - regNo='{}', type='{}', status={}, page={}, size={}", registrationNo, type, status, page, size);
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PagedResponse<VehicleResponse> response = vehicleService.listVehicles(registrationNo, type, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Vehicles retrieved successfully"));
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    @Operation(
        summary = "Create vehicle [🔒 VEHICLE_WRITE]",
        description = SecurityRoles.SWAGGER_VEHICLE_WRITE +
                      "Create a new seafood transport vehicle entry. All fields (`registrationNo`, `vehicleType`, `ownerName`, `status`) are required."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Transport vehicle creation payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = VehicleRequest.class),
            examples = {
                @ExampleObject(
                    name = "Refrigerated Truck",
                    summary = "Create an ACTIVE refrigerated truck",
                    value = """
                    {
                      "registrationNo": "KL-07-CB-4589",
                      "vehicleType": "REFRIGERATED_TRUCK",
                      "ownerName": "Kerala Coastal Logistics Ltd",
                      "status": "ACTIVE"
                    }
                    """
                ),
                @ExampleObject(
                    name = "Insulated Van",
                    summary = "Create an ACTIVE insulated van",
                    value = """
                    {
                      "registrationNo": "KL-01-AB-9921",
                      "vehicleType": "INSULATED_VAN",
                      "ownerName": "Malabar Cold Chain Transport",
                      "status": "ACTIVE"
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Vehicle created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges for vehicle write"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Vehicle with the same registration number already exists")
    })
    public ResponseEntity<ApiResponse<VehicleResponse>> createVehicle(@Valid @RequestBody VehicleRequest request) {
        log.info("REST POST /api/v1/vehicles - RegNo: {}", request.getRegistrationNo());
        VehicleResponse response = vehicleService.createVehicle(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Vehicle created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    @Operation(
        summary = "Update vehicle [🔒 VEHICLE_WRITE]",
        description = SecurityRoles.SWAGGER_VEHICLE_WRITE +
                      "Update an existing vehicle entry by ID."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Updated transport vehicle payload",
        required = true,
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = VehicleRequest.class),
            examples = {
                @ExampleObject(
                    name = "Update Vehicle Details",
                    summary = "Update owner or vehicle classification",
                    value = """
                    {
                      "registrationNo": "KL-07-CB-4589",
                      "vehicleType": "REEFER_CONTAINER",
                      "ownerName": "Kerala Coastal Logistics Ltd",
                      "status": "ACTIVE"
                    }
                    """
                ),
                @ExampleObject(
                    name = "Deactivate Vehicle",
                    summary = "Set vehicle status to INACTIVE",
                    value = """
                    {
                      "registrationNo": "KL-07-CB-4589",
                      "vehicleType": "REFRIGERATED_TRUCK",
                      "ownerName": "Kerala Coastal Logistics Ltd",
                      "status": "INACTIVE"
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Vehicle updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or malformed JSON payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges for vehicle write"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Vehicle not found with given UUID"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict - Another vehicle with the same registration number already exists")
    })
    public ResponseEntity<ApiResponse<VehicleResponse>> updateVehicle(
            @Parameter(description = "UUID of the vehicle to update", required = true, example = "7fa85f64-5717-4562-b3fc-2c963f66afa5")
            @PathVariable UUID id,
            @Valid @RequestBody VehicleRequest request) {

        log.info("REST PUT /api/v1/vehicles/{} - RegNo: {}", id, request.getRegistrationNo());
        VehicleResponse response = vehicleService.updateVehicle(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Vehicle updated successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    @Operation(
        summary = "Get vehicle by ID [🔒 ANY_STAKEHOLDER]",
        description = SecurityRoles.SWAGGER_ANY_STAKEHOLDER +
                      "Retrieve single vehicle details by UUID."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Vehicle details fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Insufficient role privileges"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Vehicle not found with given UUID")
    })
    public ResponseEntity<ApiResponse<VehicleResponse>> getVehicleById(
            @Parameter(description = "UUID of the vehicle", required = true, example = "7fa85f64-5717-4562-b3fc-2c963f66afa5")
            @PathVariable UUID id) {
        log.info("REST GET /api/v1/vehicles/{}", id);
        VehicleResponse response = vehicleService.getVehicleById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Vehicle details fetched successfully"));
    }
}
