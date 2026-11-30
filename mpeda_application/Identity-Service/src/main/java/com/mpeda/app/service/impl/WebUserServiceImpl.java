package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.ChangePasswordRequestDto;
import com.mpeda.app.dto.request.CreateUserRequestDto;
import com.mpeda.app.dto.request.ForgotPasswordRequestDto;
import com.mpeda.app.dto.request.OtpRequest;
import com.mpeda.app.dto.request.RefreshTokenRequestDto;
import com.mpeda.app.dto.request.ResetPasswordRequestDto;
import com.mpeda.app.dto.request.UpdateWebUserAdminRequestDto;
import com.mpeda.app.dto.request.UpdateWebUserProfileRequestDto;
import com.mpeda.app.dto.request.UpdateWebUserStatusRequestDto;
import com.mpeda.app.dto.request.WebLoginRequestDto;
import com.mpeda.app.dto.response.WebLoginResponseDto;
import com.mpeda.app.dto.response.WebUserResponseDto;
import com.mpeda.app.entity.Language;
import com.mpeda.app.entity.Role;
import com.mpeda.app.entity.SessionVerificationToken;
import com.mpeda.app.entity.User;
import com.mpeda.app.entity.UserRole;
import com.mpeda.app.enums.TokenStatus;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.enums.WebRole;
import com.mpeda.app.exception.AccountStatusException;
import com.mpeda.app.exception.FirstTimeLoginException;
import com.mpeda.app.exception.InvalidCredentialsException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.exception.UserAlreadyExistsException;
import com.mpeda.app.repository.LanguageRepository;
import com.mpeda.app.repository.RoleRepository;
import com.mpeda.app.repository.SessionVerificationTokenRepository;
import com.mpeda.app.repository.UserRepository;
import com.mpeda.app.security.JwtService;
import com.mpeda.app.service.interfaces.EmailService;
import com.mpeda.app.service.interfaces.MobileOtpService;
import com.mpeda.app.service.interfaces.WebUserService;
import com.mpeda.app.util.UserIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebUserServiceImpl implements WebUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final LanguageRepository languageRepository;
    private final SessionVerificationTokenRepository sessionTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final MobileOtpService mobileOtpService;
    private final UserIdGenerator userIdGenerator;

    @Override
    @Transactional(readOnly = true)
    public WebLoginResponseDto login(WebLoginRequestDto requestDto) {
        String identifier = requestDto.identifier().trim();
        String plainMobile = identifier.replaceAll("\\D", "");

        log.info("Attempting web login for identifier: {}", identifier);

        User user = userRepository.findByUserIdOrEmailOrMobileNumber(identifier, identifier, plainMobile)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid credentials. Please verify your mobile number/email and password."));

        if (user.getPassword() == null || !passwordEncoder.matches(requestDto.password(), user.getPassword())) {
            log.warn("Invalid password attempt for web user: {}", user.getUserId());
            throw new InvalidCredentialsException("Invalid credentials. Please verify your mobile number/email and password.");
        }

        // Validate that user has at least one active WebRole
        boolean hasWebRole = user.getUserRoles().stream()
                .filter(ur -> Boolean.TRUE.equals(ur.getIsActive()))
                .anyMatch(ur -> {
                    try {
                        WebRole.valueOf(ur.getRole().getName());
                        return true;
                    } catch (IllegalArgumentException | NullPointerException e) {
                        return false;
                    }
                });

        if (!hasWebRole) {
            log.warn("Web login rejected. User {} does not have any active Web roles", user.getUserId());
            throw new InvalidCredentialsException("Access denied. User is not authorized for web portal login.");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            log.warn("Web login rejected. User status: {}", user.getStatus());
            throw new AccountStatusException("Your account is not active. Status: " + user.getStatus() + ". Please contact administrator.");
        }

        // First-time login check for Web User (same as Captain): if mobileVerified is false, dispatch mobile OTP
        if (Boolean.FALSE.equals(user.getMobileVerified())) {
            log.info("First-time login detected for Web user {}. Dispatching mobile OTP for password reset.", user.getUserId());
            mobileOtpService.sendOtp(new OtpRequest(user.getMobileNumber()));

            throw new FirstTimeLoginException("Mobile number is not verified. An OTP has been sent to your registered mobile number ("
                    + user.getMobileNumber() + ") to verify and reset your default password. Please verify OTP and set your new password.", true);
        }

        String accessToken = jwtService.generateWebAccessToken(user);
        String refreshToken = jwtService.generateWebRefreshToken(user);

        log.info("Web user logged in successfully: {}", user.getUserId());

        return new WebLoginResponseDto(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getJwtExpirationSeconds(),
                true,
                toWebUserResponseDto(user)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public WebLoginResponseDto refreshToken(RefreshTokenRequestDto requestDto) {
        String refreshToken = requestDto.refreshToken();
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new InvalidCredentialsException("Refresh token is required.");
        }

        String username;
        try {
            username = jwtService.extractUsername(refreshToken);
        } catch (Exception e) {
            throw new InvalidCredentialsException("Invalid or expired refresh token.");
        }

        if (!jwtService.isTokenValid(refreshToken, username)) {
            throw new InvalidCredentialsException("Invalid or expired refresh token.");
        }

        User user = userRepository.findByUserId(username)
                .orElseThrow(() -> new InvalidCredentialsException("Web user associated with refresh token no longer exists."));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new AccountStatusException("Your account is not active. Status: " + user.getStatus());
        }

        String newAccessToken = jwtService.generateWebAccessToken(user);
        String newRefreshToken = jwtService.generateWebRefreshToken(user);

        log.info("Web access token refreshed successfully for user: {}", user.getUserId());

        return new WebLoginResponseDto(
                newAccessToken,
                newRefreshToken,
                "Bearer",
                jwtService.getJwtExpirationSeconds(),
                true,
                toWebUserResponseDto(user)
        );
    }

    @Override
    @Transactional
    public WebUserResponseDto createWebUser(CreateUserRequestDto requestDto) {
        log.info("Super Admin creating web user with email: {} and role: {}", requestDto.email(), requestDto.role());

        if (userRepository.existsByEmail(requestDto.email().trim())) {
            throw new UserAlreadyExistsException("User with email '" + requestDto.email() + "' already exists");
        }
        String cleanMobile = requestDto.mobileNumber().replaceAll("\\D", "");
        if (userRepository.existsByMobileNumber(cleanMobile)) {
            throw new UserAlreadyExistsException("User with mobile number '" + requestDto.mobileNumber() + "' already exists");
        }

        WebRole webRole = requestDto.role();

        String generatedUserId;
        do {
            generatedUserId = userIdGenerator.generateWebUserId(webRole);
        } while (userRepository.existsByUserId(generatedUserId));

        String temporaryPassword = generateSecureTemporaryPassword();

        String langCode = requestDto.language() != null ? requestDto.language().getCode() : "en";
        Language language = languageRepository.findByCodeIgnoreCase(langCode)
                .orElseGet(() -> languageRepository.findByCode("en").orElse(null));

        Role role = roleRepository.findByName(webRole.name())
                .orElseGet(() -> roleRepository.save(Role.builder()
                        .name(webRole.name())
                        .description("Web role " + webRole.name())
                        .isActive(true)
                        .build()));

        User user = User.builder()
                .userId(generatedUserId)
                .firstName(requestDto.firstName().trim())
                .middleName(requestDto.middleName() != null ? requestDto.middleName().trim() : null)
                .lastName(requestDto.lastName().trim())
                .email(requestDto.email().trim().toLowerCase())
                .mobileNumber(cleanMobile)
                .emailVerified(false)
                .mobileVerified(false)
                .status(UserStatus.ACTIVE)
                .registrationStatus("APPROVED")
                .password(passwordEncoder.encode(temporaryPassword))
                .language(language)
                .build();

        UserRole userRole = UserRole.builder()
                .user(user)
                .role(role)
                .isActive(true)
                .assignedBy("SUPER_ADMIN")
                .build();
        user.addUserRole(userRole);

        User savedUser = userRepository.save(user);
        log.info("Web user successfully created by Super Admin: ID={}, UserID={}, Role={}, MobileVerified=false",
                savedUser.getId(), savedUser.getUserId(), webRole);

        emailService.sendWelcomeUserEmail(savedUser.getEmail(), savedUser.getFullName(), savedUser.getUserId(), temporaryPassword);

        return toWebUserResponseDto(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public WebUserResponseDto getWebUserProfile(String userIdentifier) {
        log.info("Fetching web user profile for identifier: {}", userIdentifier);
        User user = userRepository.findByUserIdOrEmailOrMobileNumber(userIdentifier, userIdentifier, userIdentifier)
                .orElseThrow(() -> new ResourceNotFoundException("Web user profile not found with identifier: " + userIdentifier));
        return toWebUserResponseDto(user);
    }

    @Override
    @Transactional
    public WebUserResponseDto updateMyProfile(String userIdentifier, UpdateWebUserProfileRequestDto requestDto) {
        log.info("Updating web user profile for identifier: {}", userIdentifier);
        if (userIdentifier == null || userIdentifier.isBlank()) {
            throw new IllegalArgumentException("User identifier must not be blank.");
        }

        User user = userRepository.findByUserIdOrEmailOrMobileNumber(userIdentifier, userIdentifier, userIdentifier)
                .orElseThrow(() -> new ResourceNotFoundException("Web user not found with identifier: " + userIdentifier));

        user.setFirstName(requestDto.firstName().trim());
        user.setMiddleName(requestDto.middleName() != null && !requestDto.middleName().isBlank() ? requestDto.middleName().trim() : null);
        user.setLastName(requestDto.lastName().trim());

        if (requestDto.address() != null) {
            user.setAddress(requestDto.address().trim());
        }
        if (requestDto.organizationDetails() != null) {
            user.setOrganizationDetails(requestDto.organizationDetails().trim());
        }
        if (requestDto.language() != null && !requestDto.language().isBlank()) {
            Language language = languageRepository.findByCodeIgnoreCase(requestDto.language().trim())
                    .orElseGet(() -> languageRepository.findByCode("en").orElse(null));
            if (language != null) {
                user.setLanguage(language);
            }
        }

        User savedUser = userRepository.save(user);
        log.info("Web user profile updated successfully: {}", savedUser.getUserId());
        return toWebUserResponseDto(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<WebUserResponseDto> getWebUsers(WebRole role, UserStatus status, String search, Pageable pageable) {
        log.info("Fetching paginated web users with role={}, status={}, search={}", role, status, search);
        String trimmedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        List<String> roleNames = role != null
                ? List.of(role.name())
                : java.util.Arrays.stream(WebRole.values()).map(Enum::name).toList();
        Page<User> usersPage = userRepository.findWebUsersWithFilters(roleNames, status, trimmedSearch, pageable);
        return usersPage.map(this::toWebUserResponseDto);
    }

    @Override
    @Transactional(readOnly = true)
    public WebUserResponseDto getWebUserById(UUID id) {
        log.info("Fetching web user by ID: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Web user not found with ID: " + id));
        return toWebUserResponseDto(user);
    }

    @Override
    @Transactional
    public WebUserResponseDto updateWebUserByAdmin(UUID id, UpdateWebUserAdminRequestDto requestDto) {
        log.info("Super Admin updating web user ID: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Web user not found with ID: " + id));

        user.setFirstName(requestDto.firstName().trim());
        user.setMiddleName(requestDto.middleName() != null && !requestDto.middleName().isBlank() ? requestDto.middleName().trim() : null);
        user.setLastName(requestDto.lastName().trim());

        if (requestDto.address() != null) {
            user.setAddress(requestDto.address().trim());
        }
        if (requestDto.organizationDetails() != null) {
            user.setOrganizationDetails(requestDto.organizationDetails().trim());
        }
        if (requestDto.language() != null && !requestDto.language().isBlank()) {
            Language language = languageRepository.findByCodeIgnoreCase(requestDto.language().trim())
                    .orElseGet(() -> languageRepository.findByCode("en").orElse(null));
            if (language != null) {
                user.setLanguage(language);
            }
        }

        if (requestDto.role() != null) {
            Role newRole = roleRepository.findByName(requestDto.role().name())
                    .orElseGet(() -> roleRepository.save(Role.builder()
                            .name(requestDto.role().name())
                            .description("Web role " + requestDto.role().name())
                            .isActive(true)
                            .build()));

            UserRole activeRole = user.getUserRoles().stream()
                    .filter(ur -> Boolean.TRUE.equals(ur.getIsActive()))
                    .findFirst()
                    .orElse(null);

            if (activeRole != null) {
                activeRole.setRole(newRole);
            } else {
                UserRole userRole = UserRole.builder()
                        .user(user)
                        .role(newRole)
                        .isActive(true)
                        .assignedBy("SUPER_ADMIN")
                        .build();
                user.addUserRole(userRole);
            }
        }

        User savedUser = userRepository.save(user);
        log.info("Web user ID {} successfully updated by Super Admin", savedUser.getId());
        return toWebUserResponseDto(savedUser);
    }

    @Override
    @Transactional
    public WebUserResponseDto updateWebUserStatus(UUID id, UpdateWebUserStatusRequestDto requestDto) {
        log.info("Super Admin updating status for web user ID: {} to {}", id, requestDto.status());
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Web user not found with ID: " + id));

        user.setStatus(requestDto.status());
        User savedUser = userRepository.save(user);
        log.info("Web user ID {} status updated to {}", savedUser.getId(), savedUser.getStatus());
        return toWebUserResponseDto(savedUser);
    }

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordRequestDto requestDto) {
        String plainMobile = requestDto.mobileNumber().replaceAll("\\D", "");
        log.info("Received web forgot password request for mobile: [PROTECTED]");

        User user = userRepository.findByMobileNumber(plainMobile)
                .orElseThrow(() -> new IllegalArgumentException("No registered web user account found with mobile number: " + plainMobile));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new AccountStatusException("Your account is not active. Status: " + user.getStatus());
        }

        mobileOtpService.sendOtp(new OtpRequest(plainMobile));
        log.info("Password reset OTP dispatched for web user: {}", user.getUserId());
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequestDto request) {
        log.info("Attempting web reset password via session verification token");

        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new IllegalArgumentException("New password and confirm password do not match.");
        }

        if (request.sessionVerificationToken() == null || request.sessionVerificationToken().trim().isEmpty()) {
            throw new IllegalArgumentException("Session verification token is required.");
        }

        SessionVerificationToken token = sessionTokenRepository.findBySessionVerificationToken(request.sessionVerificationToken().trim())
                .orElseThrow(() -> new IllegalArgumentException("Invalid or non-existent session verification token. Please verify your mobile number again."));

        if (token.getStatus() == TokenStatus.CONSUMED) {
            throw new IllegalArgumentException("This session verification token has already been used. Please initiate reset password again.");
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
                .orElseThrow(() -> new IllegalArgumentException("No web user account found associated with verified mobile number."));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new AccountStatusException("Your account is currently blocked or inactive. Please contact Administrator.");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setMobileVerified(true);
        userRepository.save(user);

        token.setStatus(TokenStatus.CONSUMED);
        token.setConsumedAt(LocalDateTime.now());
        sessionTokenRepository.save(token);

        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            emailService.sendPasswordResetSuccessEmail(user.getEmail(), user.getFullName());
        }

        log.info("Password reset successfully for web user: {}, mobileVerified set to true", user.getUserId());
    }

    @Override
    @Transactional
    public void changePassword(String userIdentifier, ChangePasswordRequestDto request) {
        log.info("Attempting web change password for identifier: {}", userIdentifier);

        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new IllegalArgumentException("New password and confirm password do not match.");
        }

        User user = userRepository.findByUserIdOrEmailOrMobileNumber(userIdentifier, userIdentifier, userIdentifier)
                .orElseThrow(() -> new IllegalArgumentException("Web user not found with identifier: " + userIdentifier));

        if (user.getPassword() == null || !passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            log.warn("Current password mismatch for web user: {}", user.getUserId());
            throw new InvalidCredentialsException("Current password does not match.");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        log.info("Password changed successfully for web user: {}", user.getUserId());
    }

    private WebUserResponseDto toWebUserResponseDto(User user) {
        Set<String> roles = user.getUserRoles() != null
                ? user.getUserRoles().stream()
                        .filter(ur -> Boolean.TRUE.equals(ur.getIsActive()))
                        .map(ur -> ur.getRole().getName())
                        .collect(Collectors.toSet())
                : Collections.emptySet();

        return new WebUserResponseDto(
                user.getId(),
                user.getUserId(),
                user.getFirstName(),
                user.getMiddleName(),
                user.getLastName(),
                user.getFullName(),
                user.getEmail(),
                user.getEmailVerified(),
                user.getMobileNumber(),
                user.getMobileVerified(),
                roles,
                user.getAddress(),
                user.getOrganizationDetails(),
                user.getStatus(),
                user.getLanguage() != null ? user.getLanguage().getCode() : "en",
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }

    private String generateSecureTemporaryPassword() {
        String upper = "ABCDEFGHJKLMNPQRSTUVWXYZ";
        String lower = "abcdefghijkmnpqrstuvwxyz";
        String digits = "23456789";
        String special = "@#$%&*";
        String all = upper + lower + digits + special;

        StringBuilder sb = new StringBuilder();
        sb.append(upper.charAt(ThreadLocalRandom.current().nextInt(upper.length())));
        sb.append(lower.charAt(ThreadLocalRandom.current().nextInt(lower.length())));
        sb.append(digits.charAt(ThreadLocalRandom.current().nextInt(digits.length())));
        sb.append(special.charAt(ThreadLocalRandom.current().nextInt(special.length())));

        for (int i = 4; i < 10; i++) {
            sb.append(all.charAt(ThreadLocalRandom.current().nextInt(all.length())));
        }
        return sb.toString();
    }
}
