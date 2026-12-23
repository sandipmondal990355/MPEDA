package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.RegisterRequestDto;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.HarbourDetailsDto;
import com.mpeda.app.dto.response.RegisterResponseDto;
import com.mpeda.app.dto.response.UserResponseDto;
import com.mpeda.app.entity.Language;
import com.mpeda.app.entity.Role;
import com.mpeda.app.entity.SessionVerificationToken;
import com.mpeda.app.entity.User;
import com.mpeda.app.enums.AppLanguage;
import com.mpeda.app.enums.MobileRole;
import com.mpeda.app.enums.TokenStatus;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.mapper.UserMapper;
import com.mpeda.app.repository.DeletedUserRepository;
import com.mpeda.app.repository.ExporterAgentRepository;
import com.mpeda.app.repository.LanguageRepository;
import com.mpeda.app.repository.RoleRepository;
import com.mpeda.app.repository.SessionVerificationTokenRepository;
import com.mpeda.app.repository.UserRepository;
import com.mpeda.app.repository.VesselOwnerCaptainRepository;
import com.mpeda.app.security.JwtService;
import com.mpeda.app.service.interfaces.EmailService;
import com.mpeda.app.service.interfaces.MobileOtpService;
import com.mpeda.app.util.UserIdGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplAgentTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private LanguageRepository languageRepository;
    @Mock private SessionVerificationTokenRepository sessionTokenRepository;
    @Mock private UserMapper userMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private UserIdGenerator userIdGenerator;
    @Mock private MobileOtpService mobileOtpService;
    @Mock private EmailService emailService;
    @Mock private VesselOwnerCaptainRepository vesselOwnerCaptainRepository;
    @Mock private ExporterAgentRepository exporterAgentRepository;
    @Mock private DeletedUserRepository deletedUserRepository;
    @Mock private HarbourLookupService harbourLookupService;

    @InjectMocks
    private UserServiceImpl userService;

    private SessionVerificationToken validToken;

    @BeforeEach
    void setUp() {
        validToken = SessionVerificationToken.builder()
                .sessionVerificationToken("valid-token")
                .mobileNumber("9876543210")
                .status(TokenStatus.VERIFIED)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .build();
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when registering AGENT with null homePort")
    void registerAgent_withNullHomePort_shouldThrowException() {
        when(sessionTokenRepository.findBySessionVerificationToken("valid-token"))
                .thenReturn(Optional.of(validToken));
        when(userRepository.existsByEmail("agent@test.com")).thenReturn(false);
        when(userRepository.existsByMobileNumber("9876543210")).thenReturn(false);

        RegisterRequestDto request = new RegisterRequestDto(
                "valid-token",
                "Agent",
                null,
                "User",
                "9876543210",
                "agent@test.com",
                MobileRole.AGENT,
                AppLanguage.ENGLISH,
                null, // registrationNumber
                null  // homePort
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userService.registerUser(request));

        assertEquals("Home port is mandatory for Agent (AGENT)", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when registering AGENT with blank homePort")
    void registerAgent_withBlankHomePort_shouldThrowException() {
        when(sessionTokenRepository.findBySessionVerificationToken("valid-token"))
                .thenReturn(Optional.of(validToken));
        when(userRepository.existsByEmail("agent@test.com")).thenReturn(false);
        when(userRepository.existsByMobileNumber("9876543210")).thenReturn(false);

        RegisterRequestDto request = new RegisterRequestDto(
                "valid-token",
                "Agent",
                null,
                "User",
                "9876543210",
                "agent@test.com",
                MobileRole.AGENT,
                AppLanguage.ENGLISH,
                null,
                "   "
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userService.registerUser(request));

        assertEquals("Home port is mandatory for Agent (AGENT)", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should succeed when registering AGENT with valid homePort")
    void registerAgent_withValidHomePort_shouldSucceed() {
        UUID generatedId = UUID.randomUUID();
        when(sessionTokenRepository.findBySessionVerificationToken("valid-token"))
                .thenReturn(Optional.of(validToken));
        when(userRepository.existsByEmail("agent@test.com")).thenReturn(false);
        when(userRepository.existsByMobileNumber("9876543210")).thenReturn(false);
        when(userIdGenerator.generateMobileUserId(MobileRole.AGENT)).thenReturn("MPEDA-MOB-AG-2026-00001");
        when(userRepository.existsByUserId("MPEDA-MOB-AG-2026-00001")).thenReturn(false);

        User mappedUser = User.builder()
                .firstName("Agent")
                .lastName("User")
                .email("agent@test.com")
                .mobileNumber("9876543210")
                .homePort("Kochi")
                .build();
        when(userMapper.toEntity(any(RegisterRequestDto.class))).thenReturn(mappedUser);

        Role agentRole = Role.builder().id(UUID.randomUUID()).name("AGENT").isActive(true).build();
        when(roleRepository.findByNameIgnoreCase("AGENT")).thenReturn(Optional.of(agentRole));

        Language language = Language.builder().id(UUID.randomUUID()).code("en").name("English").build();
        when(languageRepository.findByCodeIgnoreCase("en")).thenReturn(Optional.of(language));

        User savedUser = User.builder()
                .id(generatedId)
                .userId("MPEDA-MOB-AG-2026-00001")
                .firstName("Agent")
                .lastName("User")
                .email("agent@test.com")
                .mobileNumber("9876543210")
                .homePort("Kochi")
                .build();
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(jwtService.generateRegistrationToken(savedUser)).thenReturn("temp-token");

        RegisterRequestDto request = new RegisterRequestDto(
                "valid-token",
                "Agent",
                null,
                "User",
                "9876543210",
                "agent@test.com",
                MobileRole.AGENT,
                AppLanguage.ENGLISH,
                null,
                "Kochi"
        );

        ApiResponse<RegisterResponseDto> response = userService.registerUser(request);

        assertNotNull(response);
        assertTrue(response.success());
        assertEquals(generatedId, response.data().id());
        assertEquals("temp-token", response.data().registrationToken());
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Should return homePort ID and homePortDetails object in getUserProfile")
    void getUserProfile_withHomePortId_returnsHomePortDetails() {
        UUID userId = UUID.randomUUID();
        UUID harbourId = UUID.randomUUID();
        String harbourIdStr = harbourId.toString();

        User agent = User.builder()
                .id(userId)
                .userId("MPEDA-MOB-AG-2026-00001")
                .firstName("Agent")
                .lastName("User")
                .email("agent@test.com")
                .mobileNumber("9876543210")
                .homePort(harbourIdStr)
                .status(UserStatus.ACTIVE)
                .build();

        UserResponseDto baseDto = new UserResponseDto(
                userId, "MPEDA-MOB-AG-2026-00001", "Agent", null, "User", "Agent User",
                "agent@test.com", false, "9876543210", true, Set.of("AGENT"),
                null, harbourIdStr, null, null, null, UserStatus.ACTIVE, "en", "APPROVED",
                LocalDateTime.now(), LocalDateTime.now()
        );

        HarbourDetailsDto harbourDetails = new HarbourDetailsDto(
                harbourId, "HBR-COCHIN-01", "Cochin Fisheries Harbour", "Kerala", "INDIA",
                new BigDecimal("9.9312330"), new BigDecimal("76.2673040"), true
        );

        when(userRepository.findByUserIdOrEmailOrMobileNumber("MPEDA-MOB-AG-2026-00001", "MPEDA-MOB-AG-2026-00001", "MPEDA-MOB-AG-2026-00001"))
                .thenReturn(Optional.of(agent));
        when(userMapper.toResponseDto(agent)).thenReturn(baseDto);
        when(harbourLookupService.findByHomePort(harbourIdStr)).thenReturn(harbourDetails);

        UserResponseDto profile = userService.getUserProfile("MPEDA-MOB-AG-2026-00001");

        assertNotNull(profile);
        assertEquals(harbourIdStr, profile.homePort());
        assertEquals(harbourDetails, profile.homePortDetails());
    }
}
