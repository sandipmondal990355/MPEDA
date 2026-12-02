package com.mpeda.app.controller;

import com.mpeda.app.dto.request.ChangePasswordRequestDto;
import com.mpeda.app.dto.request.CreateUserRequestDto;
import com.mpeda.app.dto.request.ForgotPasswordRequestDto;
import com.mpeda.app.dto.request.RefreshTokenRequestDto;
import com.mpeda.app.dto.request.ResetPasswordRequestDto;
import com.mpeda.app.dto.request.UpdateWebUserAdminRequestDto;
import com.mpeda.app.dto.request.UpdateWebUserProfileRequestDto;
import com.mpeda.app.dto.request.UpdateWebUserStatusRequestDto;
import com.mpeda.app.dto.request.WebLoginRequestDto;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.WebLoginResponseDto;
import com.mpeda.app.dto.response.WebUserResponseDto;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.enums.WebRole;
import com.mpeda.app.exception.InvalidCredentialsException;
import com.mpeda.app.service.interfaces.WebUserService;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/web/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Web Application APIs", description = "Endpoints for Web Portal authentication, profile, password management, and user creation")
public class WebAuthController {

    private final WebUserService webUserService;

    @Operation(
        summary = "Web Portal Login (Password) [Public]",
        description = "**Access:** Public (no authentication required)\n\n" +
                      "Authenticates internal Web staff (Super Admin, MPEDA Officer, Operator, Exporter) using mobile number or email and password. Returns access and refresh tokens along with 'isWebLogin: true' flag."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Web user login credentials",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = WebLoginRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Web Login Template",
                summary = "Web portal login template",
                value = """
                {
                  "identifier": "9876543210",
                  "password": "Password@123"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Web login successful"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Invalid credentials"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Account inactive or blocked")
    })
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<WebLoginResponseDto>> login(@Valid @RequestBody WebLoginRequestDto requestDto) {
        log.info("REST request for web login with identifier: {}", requestDto.identifier());
        WebLoginResponseDto loginData = webUserService.login(requestDto);
        return ResponseEntity.ok(ApiResponse.success("Web login successful", loginData));
    }

    @Operation(
        summary = "Refresh Web access token [Public]",
        description = "**Access:** Public (no authentication required)\n\n" +
                      "Issues a new Web Access Token and Refresh Token using a valid Web Refresh Token."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Web refresh token payload",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = RefreshTokenRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Refresh Web Token",
                summary = "Refresh Web access token using refresh token",
                value = """
                {
                  "refreshToken": "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiI5ODc2NTQzMjEwIn0.signature"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Token refreshed successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Invalid or expired refresh token")
    })
    @PostMapping("/refresh-token")
    public ResponseEntity<ApiResponse<WebLoginResponseDto>> refreshToken(@Valid @RequestBody RefreshTokenRequestDto requestDto) {
        log.info("REST request to refresh web access token");
        WebLoginResponseDto tokenData = webUserService.refreshToken(requestDto);
        return ResponseEntity.ok(ApiResponse.success("Web token refreshed successfully", tokenData));
    }

    @Operation(
        summary = "Get current authenticated Web user profile [🔒 Authenticated]",
        description = "**Access:** Authenticated (any valid Web JWT Bearer token)\n\n" +
                      "Fetches profile details of the logged-in Web user using the Web Bearer Token."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Web profile fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Web user profile not found")
    })
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<WebUserResponseDto>> getCurrentUserProfile(Authentication authentication) {
        if (authentication == null || authentication.getName() == null || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            throw new InvalidCredentialsException("Web authentication required. Please provide a valid Bearer access token.");
        }
        log.info("REST request to fetch profile for authenticated web user: {}", authentication.getName());
        WebUserResponseDto profile = webUserService.getWebUserProfile(authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("Web user profile fetched successfully", profile));
    }

    @Operation(
        summary = "Update current authenticated Web user profile [🔒 Authenticated]",
        description = "**Access:** Authenticated (any valid Web JWT Bearer token)\n\n" +
                      "Allows an authenticated Web user to update their personal details such as names, address, organization details, and preferred language."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Web user profile update payload (* indicates mandatory fields)",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = UpdateWebUserProfileRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Update Web Profile",
                summary = "Update authenticated Web user profile",
                value = """
                {
                  "firstName": "Ramesh",
                  "middleName": "Kumar",
                  "lastName": "Sharma",
                  "address": "MPEDA Regional Office, Kochi, Kerala",
                  "organizationDetails": "Capture Fisheries Division",
                  "language": "ENGLISH"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Profile updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token")
    })
    @PutMapping("/me")
    public ResponseEntity<ApiResponse<WebUserResponseDto>> updateMyProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateWebUserProfileRequestDto requestDto) {
        if (authentication == null || authentication.getName() == null || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            throw new InvalidCredentialsException("Web authentication required. Please provide a valid Bearer access token.");
        }
        log.info("REST request to update profile for authenticated web user: {}", authentication.getName());
        WebUserResponseDto updatedProfile = webUserService.updateMyProfile(authentication.getName(), requestDto);
        return ResponseEntity.ok(ApiResponse.success("Web user profile updated successfully", updatedProfile));
    }

    @Operation(
        summary = "Create Web user [🔒 SUPER_ADMIN]",
        description = "**Required Roles:** SUPER_ADMIN\n\n" +
                      "Allows Super Admin to create internal Web staff (SUPER_ADMIN, MPEDA_OFFICER, OPERATOR, EXPORTER). An auto-generated temporary password is sent to the user's email. Status is automatically set to ACTIVE."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Payload to create Web user",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CreateUserRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Create Web User Template",
                summary = "Create Web user payload template",
                value = """
                {
                  "firstName": "Ramesh",
                  "middleName": "",
                  "lastName": "Kumar",
                  "email": "ramesh@mpeda.gov.in",
                  "mobileNumber": "9876543210",
                  "role": "MPEDA_OFFICER",
                  "language": "ENGLISH"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Web user created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only Super Admin allowed"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Web user with email or mobile already exists")
    })
    @PostMapping("/users")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<WebUserResponseDto>> createUser(@Valid @RequestBody CreateUserRequestDto requestDto) {
        log.info("REST request to create web user by Super Admin with email: {}", requestDto.email());
        WebUserResponseDto createdUser = webUserService.createWebUser(requestDto);
        return new ResponseEntity<>(ApiResponse.success("Web user created successfully. Welcome email with login credentials sent to registered email.", createdUser), HttpStatus.CREATED);
    }

    @Operation(
        summary = "Get paginated list of Web users [🔒 SUPER_ADMIN]",
        description = "**Required Roles:** SUPER_ADMIN\n\n" +
                      "Fetches paginated list of Web users with optional filtering by role, status, and free-text search."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Web users fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only Super Admin allowed")
    })
    @GetMapping("/users")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Page<WebUserResponseDto>>> getWebUsers(
            @Parameter(description = "Filter by Web role (SUPER_ADMIN, MPEDA_OFFICER, OPERATOR, EXPORTER)")
            @RequestParam(required = false) WebRole role,
            @Parameter(description = "Filter by account status (ACTIVE, INACTIVE, BLOCKED)")
            @RequestParam(required = false) UserStatus status,
            @Parameter(description = "Search by name, email, mobile number, or User ID")
            @RequestParam(required = false) String search,
            @Parameter(description = "Page number (zero-based, default: 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (default: 10)")
            @RequestParam(defaultValue = "10") int size) {
        log.info("REST request to fetch web users: role={}, status={}, search={}, page={}, size={}", role, status, search, page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<WebUserResponseDto> users = webUserService.getWebUsers(role, status, search, pageable);
        return ResponseEntity.ok(ApiResponse.success("Web users fetched successfully", users));
    }

    @Operation(
        summary = "Get Web user details by ID [🔒 SUPER_ADMIN]",
        description = "**Required Roles:** SUPER_ADMIN\n\n" +
                      "Fetches profile details of a specific Web user by their UUID."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Web user details fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only Super Admin allowed"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Web user not found")
    })
    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<WebUserResponseDto>> getWebUserById(
            @Parameter(description = "UUID of the Web user")
            @PathVariable UUID id) {
        log.info("REST request to fetch web user by ID: {}", id);
        WebUserResponseDto user = webUserService.getWebUserById(id);
        return ResponseEntity.ok(ApiResponse.success("Web user details fetched successfully", user));
    }

    @Operation(
        summary = "Update Web user details [🔒 SUPER_ADMIN]",
        description = "**Required Roles:** SUPER_ADMIN\n\n" +
                      "Allows Super Admin to update Web user's name, role, address, organization details, and preferred language."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Web user update payload (* indicates mandatory fields)",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = UpdateWebUserAdminRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Update Web User",
                summary = "Update Web user details and role by Super Admin",
                value = """
                {
                  "firstName": "Ramesh",
                  "middleName": "Kumar",
                  "lastName": "Sharma",
                  "role": "MPEDA_OFFICER",
                  "address": "MPEDA Regional Office, Kochi, Kerala",
                  "organizationDetails": "Capture Fisheries Division",
                  "language": "ENGLISH"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Web user updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only Super Admin allowed"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Web user not found")
    })
    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<WebUserResponseDto>> updateWebUser(
            @Parameter(description = "UUID of the Web user to update")
            @PathVariable UUID id,
            @Valid @RequestBody UpdateWebUserAdminRequestDto requestDto) {
        log.info("REST request to update web user ID: {} by Super Admin", id);
        WebUserResponseDto updatedUser = webUserService.updateWebUserByAdmin(id, requestDto);
        return ResponseEntity.ok(ApiResponse.success("Web user updated successfully", updatedUser));
    }

    @Operation(
        summary = "Update Web user account status [🔒 SUPER_ADMIN]",
        description = "**Required Roles:** SUPER_ADMIN\n\n" +
                      "Allows Super Admin to change account status (ACTIVE, INACTIVE, BLOCKED) for a Web user."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Web user account status update payload",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = UpdateWebUserStatusRequestDto.class),
            examples = {
                @io.swagger.v3.oas.annotations.media.ExampleObject(
                    name = "Activate Web User",
                    summary = "Set Web user account status to ACTIVE",
                    value = """
                    {
                      "status": "ACTIVE"
                    }
                    """
                ),
                @io.swagger.v3.oas.annotations.media.ExampleObject(
                    name = "Deactivate Web User",
                    summary = "Set Web user account status to INACTIVE",
                    value = """
                    {
                      "status": "INACTIVE"
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Web user status updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid status"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only Super Admin allowed"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Web user not found")
    })
    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<WebUserResponseDto>> updateWebUserStatus(
            @Parameter(description = "UUID of the Web user")
            @PathVariable UUID id,
            @Valid @RequestBody UpdateWebUserStatusRequestDto requestDto) {
        log.info("REST request to update web user status for ID: {} to {}", id, requestDto.status());
        WebUserResponseDto updatedUser = webUserService.updateWebUserStatus(id, requestDto);
        return ResponseEntity.ok(ApiResponse.success("Web user status updated successfully", updatedUser));
    }

    @Operation(
        summary = "Initiate Web Forgot Password [Public]",
        description = "**Access:** Public (no authentication required)\n\n" +
                      "Validates registered mobile number of active Web user and dispatches an SMS OTP to begin the password reset process."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Registered mobile number payload for password reset",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = ForgotPasswordRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Forgot Password",
                summary = "Initiate Web password reset via registered mobile number",
                value = """
                {
                  "mobileNumber": "9876543210"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Password reset OTP sent successfully to registered mobile number"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "No web account found with this mobile number"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Account is inactive or blocked")
    })
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequestDto request) {
        log.info("REST request to initiate web forgot password for mobile: [PROTECTED]");
        webUserService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password reset OTP has been sent to your registered mobile number."));
    }

    @Operation(
        summary = "Reset Web Password with Session Verification Token [Public]",
        description = "**Access:** Public (no authentication required)\n\n" +
                      "Verifies the session verification token (obtained from mobile OTP verification) and updates Web login password."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Reset Web password payload",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = ResetPasswordRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Reset Web Password",
                summary = "Reset Web password using session verification token",
                value = """
                {
                  "sessionVerificationToken": "550e8400-e29b-41d4-a716-446655440000",
                  "newPassword": "NewPassword@123",
                  "confirmPassword": "NewPassword@123"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Web password reset successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid/expired session verification token or password mismatch"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Account is inactive or blocked")
    })
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequestDto request) {
        log.info("REST request to verify session token and reset Web Password");
        webUserService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password has been reset successfully. You can now login with your new password."));
    }

    @Operation(
        summary = "Change Web Password [🔒 Authenticated]",
        description = "**Access:** Authenticated (any valid Web JWT Bearer token)\n\n" +
                      "Allows an authenticated Web user to change their password by validating their current password."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Change password payload",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = ChangePasswordRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Change Web Password",
                summary = "Change authenticated Web user password",
                value = """
                {
                  "currentPassword": "OldPassword@123",
                  "newPassword": "NewPassword@123",
                  "confirmPassword": "NewPassword@123"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Password changed successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "New password mismatch or invalid input"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Current password does not match or unauthorized")
    })
    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangePasswordRequestDto request) {
        if (authentication == null || authentication.getName() == null || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            throw new InvalidCredentialsException("Web authentication required to change password.");
        }
        log.info("REST request to change password for authenticated web user: {}", authentication.getName());
        webUserService.changePassword(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.success("Password has been changed successfully."));
    }
}

