package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.LoginRequestDto;
import com.mpeda.app.dto.request.OtpRequest;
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
import com.mpeda.app.entity.DeletedUser;
import com.mpeda.app.entity.ExporterAgent;
import com.mpeda.app.entity.Language;
import com.mpeda.app.entity.Role;
import com.mpeda.app.entity.SessionVerificationToken;
import com.mpeda.app.entity.User;
import com.mpeda.app.entity.VesselOwnerCaptain;
import com.mpeda.app.enums.AppLanguage;
import com.mpeda.app.enums.MobileRole;
import com.mpeda.app.enums.TokenStatus;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.exception.AccountStatusException;
import com.mpeda.app.exception.FirstTimeLoginException;
import com.mpeda.app.exception.InvalidCredentialsException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.exception.UserAlreadyExistsException;
import com.mpeda.app.mapper.UserMapper;
import com.mpeda.app.repository.DeletedUserRepository;
import com.mpeda.app.repository.ExporterAgentRepository;
import com.mpeda.app.repository.LanguageRepository;
import com.mpeda.app.repository.SessionVerificationTokenRepository;
import com.mpeda.app.repository.RoleRepository;
import com.mpeda.app.repository.UserRepository;
import com.mpeda.app.repository.VesselOwnerCaptainRepository;
import com.mpeda.app.security.JwtService;
import com.mpeda.app.service.interfaces.EmailService;
import com.mpeda.app.service.interfaces.MobileOtpService;
import com.mpeda.app.service.interfaces.UserService;
import com.mpeda.app.util.UserIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final LanguageRepository languageRepository;
    private final SessionVerificationTokenRepository sessionTokenRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserIdGenerator userIdGenerator;
    private final MobileOtpService mobileOtpService;
    private final EmailService emailService;
    private final VesselOwnerCaptainRepository vesselOwnerCaptainRepository;
    private final ExporterAgentRepository exporterAgentRepository;
    private final DeletedUserRepository deletedUserRepository;
    private final HarbourLookupService harbourLookupService;

    @Override
    @Transactional
    public ApiResponse<RegisterResponseDto> registerUser(RegisterRequestDto requestDto) {
        log.info("Attempting to register user with email: {}, stakeholderType: {}",
                requestDto.email(), requestDto.stakeholderType());

        // 1. Validate Session Verification Token
        if (requestDto.sessionVerificationToken() == null || requestDto.sessionVerificationToken().trim().isEmpty()) {
            throw new IllegalArgumentException("Session verification token is required for registration");
        }

        SessionVerificationToken sessionToken = sessionTokenRepository.findBySessionVerificationToken(requestDto.sessionVerificationToken().trim())
                .orElseThrow(() -> new IllegalArgumentException("Invalid or non-existent session verification token. Please verify your mobile number."));

        if (sessionToken.getStatus() == TokenStatus.CONSUMED) {
            throw new IllegalArgumentException("This session verification token has already been used. Please verify your mobile number again.");
        }

        if (sessionToken.getExpiresAt().isBefore(LocalDateTime.now()) || sessionToken.getStatus() == TokenStatus.EXPIRED) {
            sessionToken.setStatus(TokenStatus.EXPIRED);
            sessionTokenRepository.save(sessionToken);
            throw new IllegalArgumentException("Mobile verification session has expired. Please verify your mobile number again.");
        }

        if (sessionToken.getMobileNumber() == null) {
            throw new IllegalArgumentException("This session verification token was not issued for a mobile number. Please verify your mobile number.");
        }

        // Verify that registered mobile number matches the verified mobile number
        String verifiedMobile = sessionToken.getMobileNumber().replaceAll("\\D", "");
        String requestMobile = requestDto.mobileNumber() != null ? requestDto.mobileNumber().replaceAll("\\D", "") : "";
        if (!verifiedMobile.endsWith(requestMobile) && !requestMobile.endsWith(verifiedMobile)) {
            throw new IllegalArgumentException("Mobile number in registration form does not match the verified mobile number for this session token");
        }

        // 2. Uniqueness checks
        if (requestDto.email() != null && userRepository.existsByEmail(requestDto.email())) {
            throw new UserAlreadyExistsException("User with email '" + requestDto.email() + "' already exists");
        }

        if (requestDto.mobileNumber() != null && userRepository.existsByMobileNumber(requestDto.mobileNumber())) {
            throw new UserAlreadyExistsException("User with mobile number '" + requestDto.mobileNumber() + "' already exists");
        }

        // 3. Conditional validations based on mobile role
        if (requestDto.stakeholderType() == MobileRole.VESSEL_OPERATOR) {
            if (requestDto.registrationNumber() == null || requestDto.registrationNumber().trim().isEmpty()) {
                throw new IllegalArgumentException("Registration number is mandatory for Vessel Operator (VESSEL_OPERATOR)");
            }
        }

        if (requestDto.stakeholderType() == MobileRole.AGENT) {
            if (requestDto.homePort() == null || requestDto.homePort().trim().isEmpty()) {
                throw new IllegalArgumentException("Home port is mandatory for Agent (AGENT)");
            }
        }

        // 4. Auto-generate meaningful, unique User ID (e.g. MPEDA-MOB-AG-2026-48192)
        String generatedUserId;
        do {
            generatedUserId = userIdGenerator.generateMobileUserId(requestDto.stakeholderType());
        } while (userRepository.existsByUserId(generatedUserId));

        log.info("Generated meaningful User ID: {} for role: {}", generatedUserId, requestDto.stakeholderType());

        // 5. Map DTO to User entity (MPIN is set in a subsequent one-time step)
        User user = userMapper.toEntity(requestDto);
        user.setUserId(generatedUserId);
        user.setStatus(UserStatus.PENDING);
        user.setMobileVerified(true);

        // Map stakeholder type into Role entity & assign to user via UserRole
        String roleName = requestDto.stakeholderType().name();
        Role role = roleRepository.findByNameIgnoreCase(roleName)
                .orElseGet(() -> roleRepository.save(Role.builder()
                        .name(roleName)
                        .description("Role for " + roleName)
                        .isActive(true)
                        .build()));
        user.addRole(role);

        // Assign selected Language
        Language language = languageRepository.findByCodeIgnoreCase(requestDto.language().getCode())
                .orElseThrow(() -> new IllegalArgumentException("Unsupported language selected: " + requestDto.language().getDisplayName()));
        user.setLanguage(language);

        // 5. Save User (Cascades UserRoles)
        User savedUser = userRepository.save(user);
        log.info("User registered successfully. ID: {}, UserID: {}, Status: {}, UserRoles: {}",
                savedUser.getId(), savedUser.getUserId(), savedUser.getStatus(),
                savedUser.getUserRoles().size());

        // 6. Mark session verification token as CONSUMED (strictly single-use)
        sessionToken.setStatus(TokenStatus.CONSUMED);
        sessionToken.setConsumedAt(LocalDateTime.now());
        sessionTokenRepository.save(sessionToken);
        log.info("Session verification token {} marked as CONSUMED for user: {}", sessionToken.getSessionVerificationToken(), savedUser.getUserId());

        // 7. Generate 1-hour temporary registration token for KYC & Vessel onboarding
        String registrationToken = jwtService.generateRegistrationToken(savedUser);
        RegisterResponseDto responseData = new RegisterResponseDto(
                savedUser.getId(),
                registrationToken
        );
        return ApiResponse.success(
                "User registered successfully. Please complete KYC document upload and vessel registration using the provided onboarding token.",
                responseData
        );
    }

    @Override
    @Transactional
    public void setInitialMpin(SetInitialMpinRequestDto requestDto) {
        log.info("Setting initial MPIN for user ID: {}", requestDto.id());

        if (!requestDto.mpin().equals(requestDto.confirmMpin())) {
            throw new IllegalArgumentException("MPIN and Confirm MPIN do not match.");
        }

        User user = userRepository.findById(requestDto.id())
                .orElseThrow(() -> new IllegalArgumentException("No user found with ID: " + requestDto.id()));

        // Check if MPIN is already set (strictly one-time operation for registration)
        if (user.getMpin() != null && !user.getMpin().isBlank()) {
            log.warn("Attempt to re-set initial MPIN for already configured user ID: {}", user.getId());
            throw new IllegalArgumentException("MPIN has already been configured for this account. Please use 'Forgot / Reset MPIN' if you wish to change it.");
        }

        user.setMpin(passwordEncoder.encode(requestDto.mpin()));
        userRepository.save(user);

        log.info("Initial MPIN successfully configured for user ID: {}, UserID: {}", user.getId(), user.getUserId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<LanguageResponseDto> getActiveLanguages() {
        log.info("Fetching all active languages for dropdown");
        return languageRepository.findByIsActiveTrue().stream()
                .map(lang -> {
                    AppLanguage appLang = AppLanguage.fromValue(lang.getCode());
                    String enumIdentifier = appLang != null ? appLang.name() : lang.getCode().toUpperCase();
                    String displayName = appLang != null ? appLang.getDisplayName() : lang.getName();
                    String nativeName = appLang != null ? appLang.getNativeName() : lang.getNativeName();
                    return new LanguageResponseDto(
                            enumIdentifier,
                            lang.getCode(),
                            displayName,
                            nativeName
                    );
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponseDto login(LoginRequestDto loginRequestDto) {
        String identifier = loginRequestDto.identifier().trim();
        log.info("Login attempt with identifier: [PROTECTED]");

        boolean isEmail = identifier.contains("@");
        User user;

        if (isEmail) {
            user = userRepository.findByEmail(identifier)
                    .orElseThrow(() -> new InvalidCredentialsException("Invalid Email / Mobile Number or MPIN"));
        } else {
            String digits = identifier.replaceAll("\\D", "");
            user = userRepository.findByMobileNumber(identifier)
                    .or(() -> userRepository.findByMobileNumber(digits))
                    .or(() -> digits.length() >= 10 ? userRepository.findByMobileNumber(digits.substring(digits.length() - 10)) : java.util.Optional.empty())
                    .orElseThrow(() -> new InvalidCredentialsException("Invalid Email / Mobile Number or MPIN"));
        }

        // Verify that the user has a Mobile stakeholder role
        boolean hasMobileRole = user.getUserRoles() != null && user.getUserRoles().stream()
                .anyMatch(ur -> ur.getIsActive() && java.util.Arrays.stream(MobileRole.values())
                        .anyMatch(mr -> mr.name().equalsIgnoreCase(ur.getRole().getName())));
        if (!hasMobileRole) {
            log.warn("Login rejected: User {} does not have a Mobile stakeholder role", user.getUserId());
            throw new InvalidCredentialsException("Access Denied: Account is not configured for Mobile application access.");
        }

        // Verify Mobile Credentials (4-digit numeric MPIN)
        if (user.getMpin() == null || user.getMpin().isBlank()) {
            log.warn("Login rejected: MPIN not yet set for user ID: {}", user.getId());
            throw new AccountStatusException("MPIN has not been set for this account. Please set your MPIN first.");
        }
        if (!passwordEncoder.matches(loginRequestDto.mpin(), user.getMpin())) {
            log.warn("MPIN mismatch for user login attempt: {}", user.getUserId());
            throw new InvalidCredentialsException("Invalid Email / Mobile Number or MPIN");
        }

        // Verify that the chosen login identifier is verified
        boolean isCaptain = user.getUserRoles() != null && user.getUserRoles().stream()
                .anyMatch(ur -> ur.getIsActive() && "CAPTAIN".equals(ur.getRole().getName()));

        if (isCaptain) {
            // Verify Captain is mapped to an owner
            boolean isMapped = vesselOwnerCaptainRepository.existsByCaptainUserIdAndIsDeletedFalse(user.getUserId());
            if (!isMapped) {
                log.warn("Login rejected: Captain {} is not mapped to any Vessel Owner", user.getUserId());
                throw new AccountStatusException("Captain account is not mapped to any active Vessel Operator. Please contact your Vessel Owner.");
            }

            // First-time login check for Captain: if mobileVerified is false, dispatch OTP to reset MPIN
            if (Boolean.FALSE.equals(user.getMobileVerified())) {
                log.info("First-time login detected for Captain {}. Dispatching mobile OTP for MPIN reset.", user.getUserId());
                mobileOtpService.sendOtp(new OtpRequest(user.getMobileNumber()));

                throw new FirstTimeLoginException("Mobile number is not verified. An OTP has been sent to your registered mobile number ("
                        + user.getMobileNumber() + ") to verify and reset your default MPIN. Please verify OTP and set your new MPIN.");
            }
        } else {
            if (isEmail) {
                if (Boolean.FALSE.equals(user.getEmailVerified())) {
                    log.warn("Login rejected: Email is unverified for user ID: {}", user.getId());
                    throw new AccountStatusException("Your email address is not verified. Please verify your email before logging in or log in using your verified mobile number.");
                }
            } else {
                if (Boolean.FALSE.equals(user.getMobileVerified())) {
                    log.warn("Login rejected: Mobile number is unverified for user ID: {}", user.getId());
                    throw new AccountStatusException("Your mobile number is not verified. Please verify your mobile number before logging in or log in using your verified email.");
                }
            }
        }

        // Production-grade account status verification
        validateUserStatusForLogin(user);
        System.out.println(user.getFirstName() + " " + user.getLastName() + " is logging in with status: " + user.getStatus());
        // Generate Access and Refresh Tokens (with production-grade TTLs and Captain owner claims)
        Map<String, Object> captainClaims = buildCaptainTokenClaims(user);
        String accessToken = jwtService.generateAccessToken(user, captainClaims);
        String refreshToken = jwtService.generateRefreshToken(user, captainClaims);

        log.info("User logged in successfully with {}. Status: {}", isEmail ? "email" : "mobile", user.getStatus());

        return new LoginResponseDto(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getJwtExpirationSeconds(),
                HarbourLookupService.enrich(userMapper.toResponseDto(user), harbourLookupService)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponseDto refreshToken(RefreshTokenRequestDto refreshTokenRequestDto) {
        String refreshToken = refreshTokenRequestDto.refreshToken();

        if (!jwtService.isTokenValid(refreshToken) || !"REFRESH".equals(jwtService.extractTokenType(refreshToken))) {
            throw new InvalidCredentialsException("Invalid or expired refresh token");
        }

        String userIdStr = jwtService.extractUserIdFromToken(refreshToken);
        if (userIdStr == null) {
            throw new InvalidCredentialsException("Invalid refresh token payload");
        }

        UUID userId = UUID.fromString(userIdStr);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException("User associated with token no longer exists"));

        // Verify account status during token refresh
        validateUserStatusForLogin(user);

        Map<String, Object> captainClaims = buildCaptainTokenClaims(user);
        String newAccessToken = jwtService.generateAccessToken(user, captainClaims);
        String newRefreshToken = jwtService.generateRefreshToken(user, captainClaims);

        log.info("Access token refreshed successfully for user ID: {}", userId);

        return new LoginResponseDto(
                newAccessToken,
                newRefreshToken,
                "Bearer",
                jwtService.getJwtExpirationSeconds(),
                HarbourLookupService.enrich(userMapper.toResponseDto(user), harbourLookupService)
        );
    }

    @Override
    @Transactional
    public void resetMpin(ResetMpinRequestDto request) {
        log.info("Attempting to reset MPIN via session verification token");

        if (!request.newMpin().equals(request.confirmMpin())) {
            throw new IllegalArgumentException("New MPIN and confirm MPIN do not match.");
        }

        if (request.sessionVerificationToken() == null || request.sessionVerificationToken().trim().isEmpty()) {
            throw new IllegalArgumentException("Session verification token is required.");
        }

        SessionVerificationToken token = sessionTokenRepository.findBySessionVerificationToken(request.sessionVerificationToken().trim())
                .orElseThrow(() -> new IllegalArgumentException("Invalid or non-existent session verification token. Please verify your mobile number again."));

        if (token.getStatus() == TokenStatus.CONSUMED) {
            throw new IllegalArgumentException("This session verification token has already been used. Please initiate forgot MPIN again.");
        }

        if (token.getExpiresAt().isBefore(LocalDateTime.now()) || token.getStatus() == TokenStatus.EXPIRED) {
            token.setStatus(TokenStatus.EXPIRED);
            sessionTokenRepository.save(token);
            throw new IllegalArgumentException("Session verification token has expired. Please verify your mobile number again.");
        }

        if (token.getMobileNumber() == null) {
            throw new IllegalArgumentException("This session verification token was not issued for a mobile number. Please verify your mobile number.");
        }

        String mobile = token.getMobileNumber().replaceAll("\\D", "");
        User user = userRepository.findByMobileNumber(mobile)
                .orElseThrow(() -> new IllegalArgumentException("No account found associated with verified mobile number."));

        if (user.getStatus() == UserStatus.BLOCKED || user.getStatus() == UserStatus.INACTIVE) {
            throw new AccountStatusException("Your account is currently blocked or inactive. Please contact MPEDA Administrator.");
        }

        user.setMpin(passwordEncoder.encode(request.newMpin()));
        user.setMobileVerified(true);
        userRepository.save(user);

        token.setStatus(TokenStatus.CONSUMED);
        token.setConsumedAt(LocalDateTime.now());
        sessionTokenRepository.save(token);

        log.info("MPIN reset successfully via session verification token for user: {}", user.getUserId());
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto getUserProfile(String userIdentifier) {
        log.info("Fetching authenticated user profile for identifier: [PROTECTED]");
        if (userIdentifier == null || userIdentifier.isBlank()) {
            throw new IllegalArgumentException("User identifier must not be null or blank.");
        }

        User user = userRepository.findByUserIdOrEmailOrMobileNumber(userIdentifier, userIdentifier, userIdentifier)
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found for identifier: " + userIdentifier));

        return HarbourLookupService.enrich(userMapper.toResponseDto(user), harbourLookupService);
    }

    @Override
    @Transactional
    public UserResponseDto updateUserProfile(String userIdentifier, UpdateUserProfileRequestDto requestDto) {
        log.info("Updating profile for user identifier: [PROTECTED]");
        if (userIdentifier == null || userIdentifier.isBlank()) {
            throw new IllegalArgumentException("User identifier must not be null or blank.");
        }

        User user = userRepository.findByUserIdOrEmailOrMobileNumber(userIdentifier, userIdentifier, userIdentifier)
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found for identifier: " + userIdentifier));

        user.setFirstName(requestDto.firstName().trim());
        user.setMiddleName(requestDto.middleName() != null && !requestDto.middleName().isBlank() ? requestDto.middleName().trim() : null);
        user.setLastName(requestDto.lastName().trim());
        if (requestDto.address() != null) {
            user.setAddress(requestDto.address().trim());
        }

        User updatedUser = userRepository.save(user);
        log.info("Profile updated successfully for user ID: {}", updatedUser.getUserId());
        return HarbourLookupService.enrich(userMapper.toResponseDto(updatedUser), harbourLookupService);
    }

    @Override
    @Transactional
    public RegisterCaptainResponseDto registerCaptain(String ownerIdentifier, RegisterCaptainRequestDto requestDto) {
        log.info("Vessel Operator {} registering a new Captain with mobile: [PROTECTED]", ownerIdentifier);

        User owner = getAuthenticatedVesselOperator(ownerIdentifier);

        String plainMobile = requestDto.mobileNumber().trim();
        if (userRepository.existsByMobileNumber(plainMobile)) {
            throw new UserAlreadyExistsException("Captain with mobile number " + plainMobile
                    + " is already registered in the system. Another Vessel Owner cannot register the same Captain.");
        }

        Role captainRole = roleRepository.findByName("CAPTAIN")
                .orElseThrow(() -> new IllegalStateException("CAPTAIN role is not configured in the system."));

        String langCode = requestDto.language() != null ? requestDto.language().name().toLowerCase() : "en";
        Language language = languageRepository.findByCode(langCode)
                .or(() -> languageRepository.findByCode("en"))
                .orElseGet(() -> languageRepository.findAll().stream().findFirst().orElse(null));

        String defaultMpin = "1234";
        String captainUserId = userIdGenerator.generateMobileUserId(MobileRole.CAPTAIN);

        User captain = User.builder()
                .firstName(requestDto.firstName().trim())
                .middleName(requestDto.middleName() != null && !requestDto.middleName().isBlank() ? requestDto.middleName().trim() : null)
                .lastName(requestDto.lastName().trim())
                .userId(captainUserId)
                .mobileNumber(plainMobile)
                .mobileVerified(false)
                .emailVerified(false)
                .mpin(passwordEncoder.encode(defaultMpin))
                .status(UserStatus.ACTIVE)
                .registrationStatus("APPROVED")
                .language(language)
                .build();

        captain.addRole(captainRole);
        User savedCaptain = userRepository.save(captain);

        VesselOwnerCaptain mapping = VesselOwnerCaptain.builder()
                .ownerUserId(owner.getUserId())
                .captainUserId(savedCaptain.getUserId())
                .isDeleted(false)
                .build();
        vesselOwnerCaptainRepository.save(mapping);

        log.info("Captain {} successfully registered and mapped to Vessel Operator {}", savedCaptain.getUserId(), owner.getUserId());

        return new RegisterCaptainResponseDto(
                savedCaptain.getId(),
                savedCaptain.getUserId(),
                savedCaptain.getFirstName(),
                savedCaptain.getMiddleName(),
                savedCaptain.getLastName(),
                savedCaptain.getFullName(),
                savedCaptain.getMobileNumber(),
                owner.getUserId(),
                "CAPTAIN",
                savedCaptain.getStatus(),
                savedCaptain.getMobileVerified(),
                defaultMpin,
                "Captain registered successfully with default MPIN 1234. Captain must login with default MPIN 1234 and verify mobile OTP to reset MPIN."
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDto> getCaptainsByOwner(String ownerIdentifier) {
        log.info("Fetching Captains list for Vessel Operator: {}", ownerIdentifier);
        User owner = getAuthenticatedVesselOperator(ownerIdentifier);

        List<String> captainUserIds = vesselOwnerCaptainRepository.findByOwnerUserIdAndIsDeletedFalse(owner.getUserId()).stream()
                .map(VesselOwnerCaptain::getCaptainUserId)
                .toList();

        if (captainUserIds.isEmpty()) {
            return List.of();
        }

        return HarbourLookupService.enrichAll(
                userRepository.findByUserIdInOrderByCreatedAtDesc(captainUserIds).stream()
                        .map(userMapper::toResponseDto)
                        .toList(),
                harbourLookupService);
    }

    @Override
    @Transactional
    public UserResponseDto updateCaptain(String ownerIdentifier, UUID captainId, UpdateCaptainRequestDto requestDto) {
        log.info("Vessel Operator {} updating Captain with ID: {}", ownerIdentifier, captainId);
        User owner = getAuthenticatedVesselOperator(ownerIdentifier);

        if (captainId == null) {
            throw new IllegalArgumentException("Captain ID is required.");
        }

        User captain = userRepository.findById(captainId)
                .orElseThrow(() -> new ResourceNotFoundException("Captain not found with ID: " + captainId));

        boolean hasCaptainRole = captain.getUserRoles() != null && captain.getUserRoles().stream()
                .anyMatch(ur -> ur.getIsActive() && "CAPTAIN".equals(ur.getRole().getName()));
        if (!hasCaptainRole) {
            throw new ResourceNotFoundException("Captain not found with ID: " + captainId);
        }

        boolean isMappedToOwner = vesselOwnerCaptainRepository.existsByOwnerUserIdAndCaptainUserIdAndIsDeletedFalse(
                owner.getUserId(), captain.getUserId());
        if (!isMappedToOwner) {
            log.warn("Vessel Operator {} attempted to edit Captain {} who does not belong to their fleet",
                    owner.getUserId(), captain.getUserId());
            throw new AccountStatusException("You are not authorized to edit this Captain. Captain does not belong to your fleet.");
        }

        captain.setFirstName(requestDto.firstName().trim());
        captain.setMiddleName(requestDto.middleName() != null && !requestDto.middleName().isBlank()
                ? requestDto.middleName().trim() : null);
        captain.setLastName(requestDto.lastName().trim());

        String newMobile = requestDto.mobileNumber().trim();
        if (!newMobile.equals(captain.getMobileNumber())) {
            if (userRepository.existsByMobileNumber(newMobile)) {
                throw new UserAlreadyExistsException("User with mobile number '" + newMobile + "' already exists");
            }
            captain.setMobileNumber(newMobile);
            captain.setMobileVerified(false);
        }

        if (requestDto.email() != null) {
            String trimmedEmail = requestDto.email().trim();
            if (trimmedEmail.isEmpty()) {
                captain.setEmail(null);
                captain.setEmailVerified(false);
            } else if (!trimmedEmail.equalsIgnoreCase(captain.getEmail())) {
                if (userRepository.existsByEmail(trimmedEmail)) {
                    throw new UserAlreadyExistsException("User with email '" + trimmedEmail + "' already exists");
                }
                captain.setEmail(trimmedEmail);
                captain.setEmailVerified(false);
            }
        }

        if (requestDto.address() != null) {
            String trimmedAddress = requestDto.address().trim();
            captain.setAddress(trimmedAddress.isEmpty() ? null : trimmedAddress);
        }

        if (requestDto.language() != null) {
            Language language = languageRepository.findByCodeIgnoreCase(requestDto.language().getCode())
                    .orElseThrow(() -> new IllegalArgumentException("Unsupported language selected: " + requestDto.language().getDisplayName()));
            captain.setLanguage(language);
        }

        User updatedCaptain = userRepository.save(captain);
        log.info("Captain {} updated successfully by Vessel Operator {}", updatedCaptain.getUserId(), owner.getUserId());
        return HarbourLookupService.enrich(userMapper.toResponseDto(updatedCaptain), harbourLookupService);
    }

    @Override
    @Transactional
    public void deleteCaptain(String ownerIdentifier, UUID captainId) {
        log.info("Vessel Operator {} deleting Captain with ID: {}", ownerIdentifier, captainId);
        User owner = getAuthenticatedVesselOperator(ownerIdentifier);

        if (captainId == null) {
            throw new IllegalArgumentException("Captain ID is required.");
        }

        User captain = userRepository.findById(captainId)
                .orElseThrow(() -> new ResourceNotFoundException("Captain not found with ID: " + captainId));

        boolean hasCaptainRole = captain.getUserRoles() != null && captain.getUserRoles().stream()
                .anyMatch(ur -> ur.getIsActive() && "CAPTAIN".equals(ur.getRole().getName()));
        if (!hasCaptainRole) {
            throw new ResourceNotFoundException("Captain not found with ID: " + captainId);
        }

        VesselOwnerCaptain mapping = vesselOwnerCaptainRepository
                .findByOwnerUserIdAndCaptainUserIdAndIsDeletedFalse(owner.getUserId(), captain.getUserId())
                .orElseThrow(() -> {
                    log.warn("Vessel Operator {} attempted to delete Captain {} who does not belong to their fleet",
                            owner.getUserId(), captain.getUserId());
                    return new AccountStatusException("You are not authorized to delete this Captain. Captain does not belong to your fleet.");
                });

        // 1. Archive Captain details into deleted_users table first and flush to ensure persistence before deletion
        DeletedUser deletedUser = DeletedUser.builder()
                .id(captain.getId())
                .firstName(captain.getFirstName())
                .middleName(captain.getMiddleName())
                .lastName(captain.getLastName())
                .userId(captain.getUserId())
                .mobileNumber(captain.getMobileNumber())
                .mobileVerified(captain.getMobileVerified())
                .email(captain.getEmail())
                .emailVerified(captain.getEmailVerified())
                .mpin(captain.getMpin())
                .registrationNumber(captain.getRegistrationNumber())
                .address(captain.getAddress())
                .organizationDetails(captain.getOrganizationDetails())
                .status(captain.getStatus())
                .language(captain.getLanguage())
                .registrationStatus(captain.getRegistrationStatus())
                .registrationComment(captain.getRegistrationComment())
                .createdAt(captain.getCreatedAt())
                .updatedAt(captain.getUpdatedAt())
                .deletedBy(owner.getUserId())
                .build();

        deletedUserRepository.saveAndFlush(deletedUser);
        log.info("Archived Captain {} into deleted_users table (deletedBy: {})", captain.getUserId(), owner.getUserId());

        // 2. Soft-delete owner-captain mapping (keep record with is_deleted=true) and delete Captain record from users table
        mapping.setIsDeleted(true);
        vesselOwnerCaptainRepository.saveAndFlush(mapping);
        userRepository.delete(captain);
        userRepository.flush();

        log.info("Captain {} deleted from users table by Vessel Operator {}", captain.getUserId(), owner.getUserId());
    }

    private User getAuthenticatedVesselOperator(String ownerIdentifier) {
        return getAuthenticatedUserWithRole(ownerIdentifier, "VESSEL_OPERATOR", "Vessel Operator");
    }

    private User getAuthenticatedExporter(String exporterIdentifier) {
        return getAuthenticatedUserWithRole(exporterIdentifier, "EXPORTER", "Exporter");
    }

    private User getAuthenticatedUserWithRole(String identifier, String requiredRole, String roleLabel) {
        if (identifier == null || identifier.isBlank()) {
            throw new IllegalArgumentException(roleLabel + " identifier is required.");
        }

        User user = userRepository.findByUserIdOrEmailOrMobileNumber(identifier, identifier, identifier)
                .orElseThrow(() -> new ResourceNotFoundException(roleLabel + " not found with identifier: " + identifier));

        boolean hasRole = user.getUserRoles() != null && user.getUserRoles().stream()
                .anyMatch(ur -> ur.getIsActive() && requiredRole.equals(ur.getRole().getName()));

        if (!hasRole) {
            log.warn("User {} attempted {} action without {} role", user.getUserId(), roleLabel, requiredRole);
            throw new AccountStatusException("Only authenticated " + roleLabel + "s are permitted to perform this action.");
        }

        return user;
    }

    @Override
    @Transactional
    public RegisterAgentResponseDto registerAgent(String exporterIdentifier, RegisterAgentRequestDto requestDto) {
        User exporter = getAuthenticatedExporter(exporterIdentifier);

        if (requestDto.agentId() != null && !requestDto.agentId().isBlank()) {
            String trimmedAgentId = requestDto.agentId().trim();
            User agent = resolveUserByIdOrUserId(trimmedAgentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Agent not found with agentId: " + trimmedAgentId));

            boolean isAgent = agent.getUserRoles() != null && agent.getUserRoles().stream()
                    .anyMatch(ur -> ur.getIsActive() && "AGENT".equals(ur.getRole().getName()));
            if (!isAgent) {
                throw new IllegalArgumentException("User " + trimmedAgentId + " does not have the AGENT role.");
            }
            if (agent.getStatus() == UserStatus.REJECTED || agent.getStatus() == UserStatus.BLOCKED || agent.getStatus() == UserStatus.INACTIVE) {
                throw new AccountStatusException("Agent account " + agent.getUserId() + " is not active (status: " + agent.getStatus() + ").");
            }

            ExporterAgent mapping = exporterAgentRepository
                    .findByExporterUserIdAndAgentUserId(exporter.getUserId(), agent.getUserId())
                    .orElse(null);

            if (mapping != null) {
                if (!Boolean.TRUE.equals(mapping.getIsDeleted())) {
                    throw new UserAlreadyExistsException("Agent " + agent.getUserId()
                            + " is already mapped to Exporter " + exporter.getUserId());
                }
                mapping.setIsDeleted(false);
                exporterAgentRepository.save(mapping);
            } else {
                exporterAgentRepository.save(ExporterAgent.builder()
                        .exporterUserId(exporter.getUserId())
                        .agentUserId(agent.getUserId())
                        .isDeleted(false)
                        .build());
            }

            log.info("Existing Agent {} linked to Exporter {}", agent.getUserId(), exporter.getUserId());
            return new RegisterAgentResponseDto(
                    agent.getId(),
                    agent.getUserId(),
                    agent.getFirstName(),
                    agent.getMiddleName(),
                    agent.getLastName(),
                    agent.getFullName(),
                    agent.getMobileNumber(),
                    agent.getEmail(),
                    exporter.getUserId(),
                    "AGENT",
                    agent.getStatus(),
                    agent.getMobileVerified(),
                    null,
                    true,
                    "Existing Agent linked to Exporter successfully."
            );
        }

        // Create a new AGENT user and link to Exporter
        if (requestDto.firstName() == null || requestDto.firstName().isBlank()) {
            throw new IllegalArgumentException("First name is required when creating a new Agent.");
        }
        if (requestDto.lastName() == null || requestDto.lastName().isBlank()) {
            throw new IllegalArgumentException("Last name is required when creating a new Agent.");
        }
        if (requestDto.mobileNumber() == null || !requestDto.mobileNumber().trim().matches("^[0-9]{10}$")) {
            throw new IllegalArgumentException("Valid 10-digit mobile number is required when creating a new Agent.");
        }

        String plainMobile = requestDto.mobileNumber().trim();
        if (userRepository.existsByMobileNumber(plainMobile)) {
            throw new UserAlreadyExistsException("User with mobile number " + plainMobile + " already exists.");
        }

        String email = (requestDto.email() != null && !requestDto.email().isBlank())
                ? requestDto.email().trim() : null;
        if (email != null && userRepository.existsByEmail(email)) {
            throw new UserAlreadyExistsException("User with email " + email + " already exists.");
        }

        Role agentRole = roleRepository.findByName("AGENT")
                .orElseThrow(() -> new IllegalStateException("AGENT role is not configured in the system."));

        String langCode = requestDto.language() != null ? requestDto.language().name().toLowerCase() : "en";
        Language language = languageRepository.findByCode(langCode)
                .or(() -> languageRepository.findByCode("en"))
                .orElseGet(() -> languageRepository.findAll().stream().findFirst().orElse(null));

        String defaultMpin = "1234";
        String agentUserId = userIdGenerator.generateMobileUserId(MobileRole.AGENT);

        User agent = User.builder()
                .firstName(requestDto.firstName().trim())
                .middleName(requestDto.middleName() != null && !requestDto.middleName().isBlank() ? requestDto.middleName().trim() : null)
                .lastName(requestDto.lastName().trim())
                .userId(agentUserId)
                .mobileNumber(plainMobile)
                .email(email)
                .homePort(requestDto.homePort() != null && !requestDto.homePort().isBlank() ? requestDto.homePort().trim() : null)
                .mobileVerified(false)
                .emailVerified(false)
                .mpin(passwordEncoder.encode(defaultMpin))
                .status(UserStatus.ACTIVE)
                .registrationStatus("APPROVED")
                .language(language)
                .build();

        agent.addRole(agentRole);
        User savedAgent = userRepository.save(agent);

        exporterAgentRepository.save(ExporterAgent.builder()
                .exporterUserId(exporter.getUserId())
                .agentUserId(savedAgent.getUserId())
                .isDeleted(false)
                .build());

        log.info("New Agent {} registered and mapped to Exporter {}", savedAgent.getUserId(), exporter.getUserId());
        return new RegisterAgentResponseDto(
                savedAgent.getId(),
                savedAgent.getUserId(),
                savedAgent.getFirstName(),
                savedAgent.getMiddleName(),
                savedAgent.getLastName(),
                savedAgent.getFullName(),
                savedAgent.getMobileNumber(),
                savedAgent.getEmail(),
                exporter.getUserId(),
                "AGENT",
                savedAgent.getStatus(),
                savedAgent.getMobileVerified(),
                defaultMpin,
                false,
                "Agent registered successfully with default MPIN 1234. Agent must login with default MPIN 1234 and verify mobile OTP to reset MPIN."
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDto> getAllAgents() {
        log.info("Fetching all Agents list");
        List<UserResponseDto> agents = userRepository.findByUserRoles_Role_Name("AGENT").stream()
                .map(userMapper::toResponseDto)
                .toList();
        return HarbourLookupService.enrichAll(agents, harbourLookupService);
    }

    @Override
    @Transactional(readOnly = true)
    public ExporterAgentsResponseDto getAgentsByExporterId(UUID exporterId, String callerIdentifier, boolean isAdmin) {
        log.info("Fetching Agents list for Exporter UUID: {} (caller={}, isAdmin={})", exporterId, callerIdentifier, isAdmin);
        User exporter = userRepository.findById(exporterId)
                .orElseThrow(() -> new ResourceNotFoundException("Exporter not found with id: " + exporterId));

        Set<String> exporterRoles = exporter.getUserRoles() == null
                ? Set.of()
                : exporter.getUserRoles().stream()
                        .filter(ur -> Boolean.TRUE.equals(ur.getIsActive()))
                        .map(ur -> ur.getRole().getName())
                        .collect(Collectors.toCollection(LinkedHashSet::new));

        if (!exporterRoles.contains("EXPORTER")) {
            throw new IllegalArgumentException("User with id " + exporterId + " does not have EXPORTER role.");
        }

        if (!isAdmin) {
            User caller = getAuthenticatedExporter(callerIdentifier);
            if (!caller.getId().equals(exporter.getId())) {
                throw new AccessDeniedException("Exporters can only view their own mapped agents.");
            }
        }

        List<String> agentUserIds = exporterAgentRepository.findByExporterUserIdAndIsDeletedFalse(exporter.getUserId()).stream()
                .map(ExporterAgent::getAgentUserId)
                .toList();

        List<ExporterAgentsResponseDto.AgentSummaryDto> agents = agentUserIds.isEmpty()
                ? List.of()
                : userRepository.findByUserIdInOrderByCreatedAtDesc(agentUserIds).stream()
                        .map(agent -> new ExporterAgentsResponseDto.AgentSummaryDto(
                                agent.getId(),
                                agent.getUserId(),
                                agent.getFullName(),
                                agent.getStatus()
                        ))
                        .toList();

        ExporterAgentsResponseDto.ExporterSummaryDto exporterSummary = new ExporterAgentsResponseDto.ExporterSummaryDto(
                exporter.getId(),
                exporter.getUserId(),
                exporter.getFirstName(),
                exporter.getLastName(),
                exporter.getFullName(),
                exporter.getMobileNumber(),
                exporter.getEmail(),
                exporter.getStatus(),
                "EXPORTER",
                exporterRoles
        );

        return new ExporterAgentsResponseDto(
                exporter.getId(),
                exporterSummary,
                agents.size(),
                agents
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDto> getAgentsByExporter(String exporterIdentifier) {
        log.info("Fetching Agents list for Exporter: {}", exporterIdentifier);
        User exporter = getAuthenticatedExporter(exporterIdentifier);

        List<String> agentUserIds = exporterAgentRepository.findByExporterUserIdAndIsDeletedFalse(exporter.getUserId()).stream()
                .map(ExporterAgent::getAgentUserId)
                .toList();

        if (agentUserIds.isEmpty()) {
            return List.of();
        }

        return HarbourLookupService.enrichAll(
                userRepository.findByUserIdInOrderByCreatedAtDesc(agentUserIds).stream()
                        .map(userMapper::toResponseDto)
                        .toList(),
                harbourLookupService);
    }

    private java.util.Optional<User> resolveUserByIdOrUserId(String identifier) {
        try {
            UUID uuid = UUID.fromString(identifier);
            return userRepository.findById(uuid);
        } catch (IllegalArgumentException ex) {
            return userRepository.findByUserId(identifier);
        }
    }


    private void validateUserStatusForLogin(User user) {
        if (user.getStatus() == UserStatus.PENDING) {
            log.warn("Login attempt for pending account: {}", user.getEmail());
            throw new AccountStatusException("Your account is currently PENDING verification and approval by MPEDA Administrator.");
        }
        if (user.getStatus() == UserStatus.REJECTED) {
            log.warn("Login attempt for rejected account: {}", user.getEmail());
            String reason = (user.getRegistrationComment() != null && !user.getRegistrationComment().isBlank())
                    ? " Reason: " + user.getRegistrationComment()
                    : " Please contact MPEDA Administrator.";
            throw new AccountStatusException("Your registration has been rejected by MPEDA Administrator." + reason);
        }
        if (user.getStatus() == UserStatus.BLOCKED || user.getStatus() == UserStatus.INACTIVE) {
            log.warn("Login attempt for blocked/inactive account: {}", user.getEmail());
            throw new AccountStatusException("Your account is currently blocked or inactive. Please contact MPEDA Administrator.");
        }
    }

    private void putIfNotNull(Map<String, Object> claims, String key, String value) {
        if (value != null && !value.isBlank()) {
            claims.put(key, value);
        }
    }

    private Map<String, Object> buildCaptainTokenClaims(User user) {
        Map<String, Object> claims = new HashMap<>();
        boolean isCaptain = user.getUserRoles() != null && user.getUserRoles().stream()
                .anyMatch(ur -> ur.getIsActive() && "CAPTAIN".equals(ur.getRole().getName()));

        if (isCaptain) {
            vesselOwnerCaptainRepository.findByCaptainUserIdAndIsDeletedFalse(user.getUserId()).ifPresent(mapping -> {
                userRepository.findByUserId(mapping.getOwnerUserId()).ifPresent(owner -> {
                    // Extract Primary Key UUID (id column) from User table based on Vessel Owner user_id
                    claims.put("vesselOwnerId", owner.getId().toString());
                    claims.put("vesselOwnerFirstName", owner.getFirstName());
                    claims.put("vesselOwnerMiddleName", owner.getMiddleName());
                    claims.put("vesselOwnerLastName", owner.getLastName());
                    claims.put("vesselOwnerMobileNumber", owner.getMobileNumber());
                    claims.put("vesselOwnerEmail", owner.getEmail());
                    log.info( owner.getFirstName()+"Appended vesselOwnerId PK UUID ({}) and owner details to token for Captain: {}", owner.getId(), user.getUserId());
                });
            });
        }
        return claims;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleResponseDto> getAllMobileRoles() {
        log.info("Fetching all active mobile roles from roles table");
        return roleRepository.findByIsActiveTrue().stream()
                .map(r -> new RoleResponseDto(r.getId(), r.getName(), r.getDescription(), r.getIsActive()))
                .toList();
    }
}
