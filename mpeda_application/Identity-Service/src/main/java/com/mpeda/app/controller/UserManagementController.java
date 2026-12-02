package com.mpeda.app.controller;

import com.mpeda.app.dto.request.UserVerificationRequestDto;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.UserResponseDto;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.service.interfaces.UserManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/user-management")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "User Management & Verification", description = "Endpoints for Super Admin and MPEDA Officer to manage, approve, and reject stakeholder users")
public class UserManagementController {

    private final UserManagementService userManagementService;

    @Operation(
        summary = "Get pending registration requests [🔒 SUPER_ADMIN, MPEDA_OFFICER]",
        description = "**Required Roles:** SUPER_ADMIN or MPEDA_OFFICER\n\n" +
                      "Fetch paginated list of stakeholders currently in PENDING state awaiting Admin verification."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Pending users list fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only SUPER_ADMIN or MPEDA_OFFICER allowed")
    })
    @GetMapping("/pending")
    public ResponseEntity<ApiResponse<Page<UserResponseDto>>> getPendingUsers(
            @Parameter(description = "Zero-based page number (default: 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (default: 10)")
            @RequestParam(defaultValue = "10") int size) {
        
        log.info("REST request to fetch pending users page: {}, size: {}", page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<UserResponseDto> pendingUsers = userManagementService.getPendingUsers(pageable);
        return ResponseEntity.ok(ApiResponse.success("Pending users fetched successfully", pendingUsers));
    }

    @Operation(
        summary = "Get users by status [🔒 SUPER_ADMIN, MPEDA_OFFICER]",
        description = "**Required Roles:** SUPER_ADMIN or MPEDA_OFFICER\n\n" +
                      "Fetch paginated list of stakeholders filtered by status (PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE)."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Users list fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only SUPER_ADMIN or MPEDA_OFFICER allowed")
    })
    @GetMapping("/status/{status}")
    public ResponseEntity<ApiResponse<Page<UserResponseDto>>> getUsersByStatus(
            @Parameter(description = "User status filter (PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE)")
            @PathVariable UserStatus status,
            @Parameter(description = "Zero-based page number (default: 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (default: 10)")
            @RequestParam(defaultValue = "10") int size) {
        
        log.info("REST request to fetch users by status: {}, page: {}, size: {}", status, page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<UserResponseDto> users = userManagementService.getUsersByStatus(status, pageable);
        return ResponseEntity.ok(ApiResponse.success("Users fetched successfully", users));
    }

    @Operation(
        summary = "Get user details by ID [🔒 SUPER_ADMIN, MPEDA_OFFICER]",
        description = "**Required Roles:** SUPER_ADMIN or MPEDA_OFFICER\n\n" +
                      "Fetch full stakeholder profile for officer review."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User details fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found with given ID"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only SUPER_ADMIN or MPEDA_OFFICER allowed")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponseDto>> getUserDetails(
            @Parameter(description = "UUID of the user")
            @PathVariable UUID id) {
        
        log.info("REST request to fetch user details for ID: {}", id);
        UserResponseDto userData = userManagementService.getUserDetails(id);
        return ResponseEntity.ok(ApiResponse.success("User details fetched successfully", userData));
    }

    @Operation(
        summary = "Verify, approve, or reject user [🔒 SUPER_ADMIN, MPEDA_OFFICER]",
        description = "**Required Roles:** SUPER_ADMIN or MPEDA_OFFICER\n\n" +
                      "Update user status to ACTIVE (Approve) or REJECTED (Reject with mandatory comment). Returns updated user profile."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Payload to approve or reject user registration",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = UserVerificationRequestDto.class),
            examples = {
                @io.swagger.v3.oas.annotations.media.ExampleObject(
                    name = "Approve User Registration",
                    summary = "Approve user and set ACTIVE",
                    value = """
                    {
                      "status": "ACTIVE",
                      "comment": "All documents verified successfully"
                    }
                    """
                ),
                @io.swagger.v3.oas.annotations.media.ExampleObject(
                    name = "Reject User Registration",
                    summary = "Reject user with reason",
                    value = """
                    {
                      "status": "REJECTED",
                      "comment": "Invalid registration license or blurred KYC document"
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User status updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid status update or missing rejection comment"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden")
    })
    @PutMapping("/{id}/verify")
    public ResponseEntity<ApiResponse<UserResponseDto>> verifyUser(
            @Parameter(description = "UUID of the user to verify")
            @PathVariable UUID id,
            @Valid @RequestBody UserVerificationRequestDto requestDto) {
        
        log.info("REST request to verify user ID: {} with status: {}", id, requestDto.status());
        UserResponseDto updatedUser = userManagementService.verifyUser(id, requestDto);
        String message = requestDto.status() == UserStatus.ACTIVE 
                ? "User registration approved successfully" 
                : "User registration rejected successfully";
        return ResponseEntity.ok(ApiResponse.success(message, updatedUser));
    }
}
