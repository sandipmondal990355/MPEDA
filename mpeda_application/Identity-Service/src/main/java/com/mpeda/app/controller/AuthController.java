package com.mpeda.app.controller;

import com.mpeda.app.dto.request.LoginRequestDto;
import com.mpeda.app.dto.request.RefreshTokenRequestDto;
import com.mpeda.app.dto.request.RegisterAgentRequestDto;
import com.mpeda.app.dto.request.RegisterCaptainRequestDto;
import com.mpeda.app.dto.request.RegisterRequestDto;
import com.mpeda.app.dto.request.ResetMpinRequestDto;
import com.mpeda.app.dto.request.SetInitialMpinRequestDto;
import com.mpeda.app.dto.request.UpdateCaptainRequestDto;
import com.mpeda.app.dto.request.UpdateUserProfileRequestDto;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.ExporterAgentsResponseDto;
import com.mpeda.app.dto.response.LanguageResponseDto;
import com.mpeda.app.dto.response.LoginResponseDto;
import com.mpeda.app.dto.response.RegisterAgentResponseDto;
import com.mpeda.app.dto.response.RegisterCaptainResponseDto;
import com.mpeda.app.dto.response.RegisterResponseDto;
import com.mpeda.app.dto.response.RoleResponseDto;
import com.mpeda.app.dto.response.UserResponseDto;
import com.mpeda.app.exception.InvalidCredentialsException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import com.mpeda.app.service.interfaces.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication & Registration", description = "Endpoints for user registration and authentication")
public class AuthController {

    private final UserService userService;

    @Operation(
        summary = "Get active languages for dropdown [Public]",
        description = "**Access:** Public (no authentication required)\n\n" +
                      "Fetch list of all supported active languages for user selection during registration."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Languages fetched successfully")
    })
    @GetMapping("/languages")
    public ResponseEntity<ApiResponse<List<LanguageResponseDto>>> getLanguages() {
        log.info("REST request to fetch active languages for registration dropdown");
        List<LanguageResponseDto> languages = userService.getActiveLanguages();
        return ResponseEntity.ok(ApiResponse.success("Languages fetched successfully", languages));
    }

    @Operation(
        summary = "Get all mobile roles for dropdown [Public]",
        description = "**Access:** Public (no authentication required)\n\n" +
                      "Fetch public list of all active mobile application roles (VESSEL_OPERATOR, CAPTAIN, AGENT, PROCESSING_UNIT, EXPORTER) for selection during registration and onboarding."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Mobile roles fetched successfully")
    })
    @GetMapping("/mobile-roles")
    public ResponseEntity<ApiResponse<List<RoleResponseDto>>> getAllMobileRoles() {
        log.info("REST request to fetch all active mobile roles for dropdown");
        List<RoleResponseDto> roles = userService.getAllMobileRoles();
        return ResponseEntity.ok(ApiResponse.success("Mobile roles fetched successfully", roles));
    }

    @Operation(
        summary = "Register new user [Public]",
        description = "**Access:** Public (no authentication required)\n\n" +
                      "Register a new stakeholder user. Returns user ID and a temporary 1-hour registration token to authenticate KYC document upload and vessel registration. Fields marked with * are mandatory. Registration number is mandatory for VESSEL_OPERATOR. Home port is mandatory for AGENT."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Registration payload (* indicates mandatory fields)",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = RegisterRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Blank Registration Template",
                summary = "Blank template with empty values",
                value = """
                {
                  "sessionVerificationToken": "",
                  "firstName": "",
                  "middleName": "",
                  "lastName": "",
                  "mobileNumber": "",
                  "email": "",
                  "stakeholderType": "",
                  "language": "",
                  "registrationNumber": "",
                  "homePort": ""
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Registration request received and pending approval"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed for input fields"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "User with given email or mobile number already exists")
    })
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterResponseDto>> registerUser(@Valid @RequestBody RegisterRequestDto requestDto) {
        log.info("REST request to register user with email: {} and stakeholder: {}", requestDto.email(), requestDto.stakeholderType());
        ApiResponse<RegisterResponseDto> response = userService.registerUser(requestDto);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @Operation(
        summary = "Set initial MPIN after registration [Public]",
        description = "**Access:** Public (no authentication required)\n\n" +
                      "One-time initial MPIN configuration for a newly registered user using the User ID (UUID) returned from registration. This endpoint cannot be used if an MPIN is already set (use reset password/MPIN instead)."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Initial MPIN payload",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = SetInitialMpinRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Blank Set MPIN Template",
                summary = "Blank template with empty values",
                value = """
                {
                  "id": "",
                  "mpin": "",
                  "confirmMpin": ""
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "MPIN set successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid payload, MPIN mismatch, or MPIN already set for this account"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    })
    @PostMapping("/set-mpin")
    public ResponseEntity<ApiResponse<Void>> setInitialMpin(@Valid @RequestBody SetInitialMpinRequestDto requestDto) {
        log.info("REST request to set initial MPIN for user ID: {}", requestDto.id());
        userService.setInitialMpin(requestDto);
        return ResponseEntity.ok(ApiResponse.success("MPIN set successfully", null));
    }

    @Operation(
        summary = "Mobile App Login (4-digit MPIN) [Public]",
        description = """
            **Access:** Public (no authentication required)

            Authenticates mobile application users (Vessel Operators, Captains, Agents, Exporters, Processing Units, Administrators, and Super Administrators) using registered Mobile Number or Email along with their 4-digit numeric MPIN.
            
            Returns Access Token, Refresh Token, and User Details upon success.
            """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Mobile user login credentials using 4-digit MPIN",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = LoginRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Mobile App Login (MPIN)",
                summary = "Mobile App login using 4-digit MPIN",
                value = """
                {
                  "identifier": "9876543210",
                  "mpin": "1234"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Authentication successful, tokens issued"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "202", description = "First-time login: Mobile OTP dispatched to reset default MPIN"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid request payload"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Invalid credentials (MPIN or identifier mismatch)"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Identifier (Email/Mobile) is not verified or account is not approved/active")
    })
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponseDto>> login(@Valid @RequestBody LoginRequestDto loginRequestDto) {
        log.info("REST request for mobile login with identifier: {}", loginRequestDto.identifier());
        LoginResponseDto loginData = userService.login(loginRequestDto);
        return ResponseEntity.ok(ApiResponse.success("Login successful", loginData));
    }

    @Operation(
        summary = "Refresh access token [Public]",
        description = "**Access:** Public (no authentication required)\n\n" +
                      "Issue a new Access Token and Refresh Token using a valid existing Refresh Token."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Refresh token payload",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = RefreshTokenRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Refresh Access Token",
                summary = "Refresh mobile access token using refresh token",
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
    public ResponseEntity<ApiResponse<LoginResponseDto>> refreshToken(@Valid @RequestBody RefreshTokenRequestDto refreshTokenRequestDto) {
        log.info("REST request to refresh access token");
        LoginResponseDto tokenData = userService.refreshToken(refreshTokenRequestDto);
        return ResponseEntity.ok(ApiResponse.success("Token refreshed successfully", tokenData));
    }

    @Operation(
        summary = "Reset MPIN with Session Verification Token [Public]",
        description = "**Access:** Public (no authentication required)\n\n" +
                      "Verifies the session verification token (obtained from mobile OTP verification) and updates user 4-digit numeric MPIN for Mobile App."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Payload to reset MPIN",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = ResetMpinRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Reset MPIN Template",
                summary = "Reset MPIN using session verification token",
                value = """
                {
                  "sessionVerificationToken": "",
                  "newMpin": "",
                  "confirmMpin": ""
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "MPIN reset successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid/expired session verification token or MPIN mismatch"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Account is inactive or blocked")
    })
    @PostMapping("/reset-mpin")
    public ResponseEntity<ApiResponse<Void>> resetMpin(@Valid @RequestBody ResetMpinRequestDto request) {
        log.info("REST request to verify session token and reset MPIN");
        userService.resetMpin(request);
        return ResponseEntity.ok(ApiResponse.success("MPIN has been reset successfully. You can now login with your new MPIN."));
    }

    @Operation(
        summary = "Get current authenticated user profile [🔒 Authenticated]",
        description = "**Access:** Authenticated (any valid JWT Bearer token)\n\n" +
                      "Fetches the full profile details of the currently authenticated user based on the JWT Access Token in the Authorization header. Returns UserResponseDto. Sensitive credentials (MPIN and Password) are strictly excluded from the response."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User profile fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer access token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User profile not found")
    })
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponseDto>> getCurrentUserProfile(
            Authentication authentication) {
        if (authentication == null || authentication.getName() == null || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            throw new InvalidCredentialsException("User authentication required. Please provide a valid Bearer access token.");
        }
        log.info("REST request to fetch profile for authenticated user: {}", authentication.getName());
        UserResponseDto userProfile = userService.getUserProfile(authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("User profile fetched successfully", userProfile));
    }

    @Operation(
        summary = "Update current authenticated user profile [🔒 Authenticated]",
        description = "**Access:** Authenticated (any valid JWT Bearer token)\n\n" +
                      "Allows an authenticated user to update their personal profile information (firstName, middleName, lastName, address) based on their JWT Access Token in the Authorization header. Returns updated UserResponseDto."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Profile update payload with editable fields (* indicates mandatory fields)",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = UpdateUserProfileRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Update Profile Template",
                summary = "Update profile template",
                value = """
                {
                  "firstName": "Akshay",
                  "middleName": "Kumar",
                  "lastName": "Singh",
                  "address": "Industrial Area, Kochi, Kerala"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User profile updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed for input fields"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer access token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User profile not found")
    })
    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserResponseDto>> updateUserProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateUserProfileRequestDto requestDto) {
        if (authentication == null || authentication.getName() == null || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            throw new InvalidCredentialsException("User authentication required. Please provide a valid Bearer access token.");
        }
        log.info("REST request to update profile for authenticated user: {}", authentication.getName());
        UserResponseDto updatedProfile = userService.updateUserProfile(authentication.getName(), requestDto);
        return ResponseEntity.ok(ApiResponse.success("User profile updated successfully", updatedProfile));
    }

    @Operation(
        summary = "Register Vessel Captain [🔒 VESSEL_OPERATOR]",
        description = "**Required Roles:** VESSEL_OPERATOR\n\n" +
                      "Allows an authenticated Vessel Operator to register a Captain under their fleet. Sets default MPIN (1234) and mobileVerified to false. On Captain's first login, an OTP is dispatched to reset their MPIN."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Captain registration payload",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = RegisterCaptainRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Register Captain Template",
                summary = "Captain registration payload template",
                value = """
                {
                  "firstName": "Suresh",
                  "middleName": "",
                  "lastName": "Nair",
                  "mobileNumber": "9876543210",
                  "language": "ENGLISH"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Captain registered successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed for input fields"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only Vessel Operator allowed"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "User with given mobile number already exists")
    })
    @PostMapping("/register-captain")
    @PreAuthorize("hasRole('VESSEL_OPERATOR')")
    public ResponseEntity<ApiResponse<RegisterCaptainResponseDto>> registerCaptain(
            Authentication authentication,
            @Valid @RequestBody RegisterCaptainRequestDto requestDto) {
        if (authentication == null || authentication.getName() == null || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            throw new InvalidCredentialsException("User authentication required. Please provide a valid Bearer access token.");
        }
        log.info("REST request by Vessel Operator {} to register Captain with mobile: {}", authentication.getName(), requestDto.mobileNumber());
        RegisterCaptainResponseDto response = userService.registerCaptain(authentication.getName(), requestDto);
        return new ResponseEntity<>(ApiResponse.success("Captain registered successfully with default MPIN 1234. Captain must verify mobile OTP on first login to reset MPIN.", response), HttpStatus.CREATED);
    }

    @Operation(
        summary = "Get list of Captains under Vessel Owner [🔒 VESSEL_OPERATOR]",
        description = "**Required Roles:** VESSEL_OPERATOR\n\n" +
                      "Fetches all Captains registered under the currently authenticated Vessel Operator (role: VESSEL_OPERATOR)."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Captains fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only Vessel Operator allowed")
    })
    @GetMapping("/captains")
    @PreAuthorize("hasRole('VESSEL_OPERATOR')")
    public ResponseEntity<ApiResponse<List<UserResponseDto>>> getMyCaptains(Authentication authentication) {
        if (authentication == null || authentication.getName() == null || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            throw new InvalidCredentialsException("User authentication required. Please provide a valid Bearer access token.");
        }
        log.info("REST request by Vessel Operator {} to fetch their Captains", authentication.getName());
        List<UserResponseDto> captains = userService.getCaptainsByOwner(authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("Captains fetched successfully", captains));
    }

    @Operation(
        summary = "Edit Captain details [🔒 VESSEL_OPERATOR]",
        description = "**Required Roles:** VESSEL_OPERATOR\n\n" +
                      "Allows an authenticated Vessel Operator (role: VESSEL_OPERATOR) to edit details of a Captain belonging to their fleet."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Updated Captain details payload (* indicates mandatory fields)",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = UpdateCaptainRequestDto.class),
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                name = "Update Captain Template",
                summary = "Update Captain details payload template",
                value = """
                {
                  "firstName": "Suresh",
                  "middleName": "",
                  "lastName": "Nair",
                  "mobileNumber": "9876543210",
                  "email": "suresh.nair@example.com",
                  "address": "Harbour Road, Kochi, Kerala",
                  "language": "ENGLISH"
                }
                """
            )
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Captain details updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed for input fields"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only Vessel Operator allowed or Captain does not belong to your fleet"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Captain not found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Mobile number or email already exists")
    })
    @PutMapping("/captains/{captainId}")
    @PreAuthorize("hasRole('VESSEL_OPERATOR')")
    public ResponseEntity<ApiResponse<UserResponseDto>> updateCaptain(
            Authentication authentication,
            @Parameter(description = "UUID of the Captain to update")
            @PathVariable UUID captainId,
            @Valid @RequestBody UpdateCaptainRequestDto requestDto) {
        if (authentication == null || authentication.getName() == null || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            throw new InvalidCredentialsException("User authentication required. Please provide a valid Bearer access token.");
        }
        log.info("REST request by Vessel Operator {} to update Captain ID: {}", authentication.getName(), captainId);
        UserResponseDto updatedCaptain = userService.updateCaptain(authentication.getName(), captainId, requestDto);
        return ResponseEntity.ok(ApiResponse.success("Captain details updated successfully", updatedCaptain));
    }

    @Operation(
        summary = "Delete Captain [🔒 VESSEL_OPERATOR]",
        description = "**Required Roles:** VESSEL_OPERATOR\n\n" +
                      "Allows an authenticated Vessel Operator (role: VESSEL_OPERATOR) to delete a Captain belonging to their fleet. Archives the Captain's details in deleted_users, marks the vessel_owner_captains mapping as is_deleted=true, and deletes the Captain from users."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Captain deleted successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only Vessel Operator allowed or Captain does not belong to your fleet"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Captain not found")
    })
    @DeleteMapping("/captains/{captainId}")
    @PreAuthorize("hasRole('VESSEL_OPERATOR')")
    public ResponseEntity<ApiResponse<Void>> deleteCaptain(
            Authentication authentication,
            @Parameter(description = "UUID of the Captain to delete")
            @PathVariable UUID captainId) {
        if (authentication == null || authentication.getName() == null || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            throw new InvalidCredentialsException("User authentication required. Please provide a valid Bearer access token.");
        }
        log.info("REST request by Vessel Operator {} to delete Captain ID: {}", authentication.getName(), captainId);
        userService.deleteCaptain(authentication.getName(), captainId);
        return ResponseEntity.ok(ApiResponse.success("Captain deleted successfully", null));
    }

    @Operation(
        summary = "Register or Link Agent under Exporter [🔒 EXPORTER]",
        description = "**Required Roles:** EXPORTER\n\n" +
                      "Allows an authenticated Exporter to either link an existing Agent (by providing `agentId`, UUID or `MPEDA-MOB-AG-...` userId) or create a new Agent under their network (by omitting `agentId` and providing `firstName`, `lastName`, and `mobileNumber`). " +
                      "When creating a new Agent, sets default MPIN (`1234`) and `mobileVerified=false`. Multiple Exporters can map the same Agent."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Agent registration or linking payload",
        required = true,
        content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "application/json",
            schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = RegisterAgentRequestDto.class),
            examples = {
                @io.swagger.v3.oas.annotations.media.ExampleObject(
                    name = "Link Existing Agent",
                    summary = "Link an already-registered Agent by agentId",
                    value = """
                    {
                      "agentId": "MPEDA-MOB-AG-2026-72158"
                    }
                    """
                ),
                @io.swagger.v3.oas.annotations.media.ExampleObject(
                    name = "Create New Agent",
                    summary = "Register a new Agent under the Exporter",
                    value = """
                    {
                      "firstName": "Akash",
                      "middleName": "",
                      "lastName": "Kamble",
                      "mobileNumber": "9876543210",
                      "email": "agent@example.com",
                      "homePort": "46252953-5aab-46d4-a57f-99a121b25481",
                      "language": "ENGLISH"
                    }
                    """
                )
            }
        )
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Agent linked or registered successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed, missing required fields, or user does not have AGENT role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only Exporter allowed"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Agent not found for provided agentId"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Agent already mapped to this Exporter or mobile/email already exists")
    })
    @PostMapping("/register-agent")
    @PreAuthorize("hasRole('EXPORTER')")
    public ResponseEntity<ApiResponse<RegisterAgentResponseDto>> registerAgent(
            Authentication authentication,
            @Valid @RequestBody RegisterAgentRequestDto requestDto) {
        if (authentication == null || authentication.getName() == null || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            throw new InvalidCredentialsException("User authentication required. Please provide a valid Bearer access token.");
        }
        log.info("REST request by Exporter {} to register/link Agent (agentId={})", authentication.getName(), requestDto.agentId());
        RegisterAgentResponseDto response = userService.registerAgent(authentication.getName(), requestDto);
        return new ResponseEntity<>(ApiResponse.success(response.message(), response), HttpStatus.CREATED);
    }

    @Operation(
        summary = "Get list of Agents [🔒 ADMIN]",
        description = "**Required Roles:** ADMIN\n\n" +
                      "Fetches all registered Agents."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Agents fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only Admin allowed")
    })
    @GetMapping("/agents")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<UserResponseDto>>> getAllAgents(Authentication authentication) {
        if (authentication == null || authentication.getName() == null || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            throw new InvalidCredentialsException("User authentication required. Please provide a valid Bearer access token.");
        }
        log.info("REST request by Admin {} to fetch all Agents", authentication.getName());
        List<UserResponseDto> agents = userService.getAllAgents();
        return ResponseEntity.ok(ApiResponse.success("Agents fetched successfully", agents));
    }

    @Operation(
        summary = "Get list of Agents under Exporter [🔒 EXPORTER, ADMIN]",
        description = "**Required Roles:** EXPORTER or ADMIN\n\n" +
                      "Fetches all active Agents mapped under the specified Exporter UUID."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Agents fetched successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Target user does not have EXPORTER role"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - Only Exporter or Admin allowed"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Exporter not found")
    })
    @GetMapping("/exporters/{exporterId}/agents")
    @PreAuthorize("hasAnyRole('EXPORTER', 'ADMIN')")
    public ResponseEntity<ApiResponse<ExporterAgentsResponseDto>> getAgentsByExporterId(
            Authentication authentication,
            @Parameter(description = "Exporter UUID", example = "e2f82ea2-5a56-40df-9214-b6ddbfa32808")
            @PathVariable UUID exporterId) {
        if (authentication == null || authentication.getName() == null || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            throw new InvalidCredentialsException("User authentication required. Please provide a valid Bearer access token.");
        }
        boolean isAdmin = authentication.getAuthorities() != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        log.info("REST request by {} (isAdmin={}) to fetch Agents for Exporter {}", authentication.getName(), isAdmin, exporterId);
        ExporterAgentsResponseDto response = userService.getAgentsByExporterId(exporterId, authentication.getName(), isAdmin);
        return ResponseEntity.ok(ApiResponse.success("Agents fetched successfully", response));
    }
}
