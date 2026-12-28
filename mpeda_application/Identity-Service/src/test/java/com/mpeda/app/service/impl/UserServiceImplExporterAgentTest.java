package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.RegisterAgentRequestDto;
import com.mpeda.app.dto.response.ExporterAgentsResponseDto;
import com.mpeda.app.dto.response.RegisterAgentResponseDto;
import com.mpeda.app.dto.response.UserResponseDto;
import com.mpeda.app.entity.ExporterAgent;
import com.mpeda.app.entity.Language;
import com.mpeda.app.entity.Role;
import com.mpeda.app.entity.User;
import com.mpeda.app.entity.UserRole;
import com.mpeda.app.enums.AppLanguage;
import com.mpeda.app.enums.MobileRole;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.exception.ResourceNotFoundException;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplExporterAgentTest {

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

    @Test
    void registerAgent_withExistingAgentId_linksAgentToExporter() {
        User exporter = userWithRole("MPEDA-MOB-EX-2026-00001", "EXPORTER");
        User existingAgent = userWithRole("MPEDA-MOB-AG-2026-72158", "AGENT");

        when(userRepository.findByUserIdOrEmailOrMobileNumber(exporter.getUserId(), exporter.getUserId(), exporter.getUserId()))
                .thenReturn(Optional.of(exporter));
        when(userRepository.findByUserId(existingAgent.getUserId())).thenReturn(Optional.of(existingAgent));
        when(exporterAgentRepository.findByExporterUserIdAndAgentUserId(exporter.getUserId(), existingAgent.getUserId()))
                .thenReturn(Optional.empty());
        when(exporterAgentRepository.save(any(ExporterAgent.class))).thenAnswer(inv -> inv.getArgument(0));

        RegisterAgentRequestDto req = new RegisterAgentRequestDto(
                existingAgent.getUserId(), null, null, null, null, null, null, null);

        RegisterAgentResponseDto resp = userService.registerAgent(exporter.getUserId(), req);

        assertTrue(resp.linkedExisting());
        assertNull(resp.defaultMpin());
        assertEquals(existingAgent.getUserId(), resp.userId());
        assertEquals(exporter.getUserId(), resp.exporterUserId());
        verify(userRepository, never()).save(any());
        verify(exporterAgentRepository).save(any(ExporterAgent.class));
    }

    @Test
    void registerAgent_withUnknownAgentId_throwsResourceNotFound() {
        User exporter = userWithRole("MPEDA-MOB-EX-2026-00001", "EXPORTER");
        when(userRepository.findByUserIdOrEmailOrMobileNumber(exporter.getUserId(), exporter.getUserId(), exporter.getUserId()))
                .thenReturn(Optional.of(exporter));
        when(userRepository.findByUserId("MPEDA-MOB-AG-MISSING")).thenReturn(Optional.empty());

        RegisterAgentRequestDto req = new RegisterAgentRequestDto(
                "MPEDA-MOB-AG-MISSING", null, null, null, null, null, null, null);

        assertThrows(ResourceNotFoundException.class, () -> userService.registerAgent(exporter.getUserId(), req));
    }

    @Test
    void registerAgent_withNonAgentRoleUser_throwsIllegalArgument() {
        User exporter = userWithRole("MPEDA-MOB-EX-2026-00001", "EXPORTER");
        User captain = userWithRole("MPEDA-MOB-CP-2026-11111", "CAPTAIN");

        when(userRepository.findByUserIdOrEmailOrMobileNumber(exporter.getUserId(), exporter.getUserId(), exporter.getUserId()))
                .thenReturn(Optional.of(exporter));
        when(userRepository.findByUserId(captain.getUserId())).thenReturn(Optional.of(captain));

        RegisterAgentRequestDto req = new RegisterAgentRequestDto(
                captain.getUserId(), null, null, null, null, null, null, null);

        assertThrows(IllegalArgumentException.class, () -> userService.registerAgent(exporter.getUserId(), req));
    }

    @Test
    void registerAgent_withoutAgentId_createsNewAgentAndMapsToExporter() {
        User exporter = userWithRole("MPEDA-MOB-EX-2026-00001", "EXPORTER");
        Role agentRole = Role.builder().id(UUID.randomUUID()).name("AGENT").isActive(true).build();
        Language en = Language.builder().id(UUID.randomUUID()).code("en").name("English").build();

        when(userRepository.findByUserIdOrEmailOrMobileNumber(exporter.getUserId(), exporter.getUserId(), exporter.getUserId()))
                .thenReturn(Optional.of(exporter));
        when(userRepository.existsByMobileNumber("9876543210")).thenReturn(false);
        when(roleRepository.findByName("AGENT")).thenReturn(Optional.of(agentRole));
        lenient().when(languageRepository.findByCode(anyString())).thenReturn(Optional.of(en));
        when(userIdGenerator.generateMobileUserId(MobileRole.AGENT)).thenReturn("MPEDA-MOB-AG-2026-99999");
        when(passwordEncoder.encode("1234")).thenReturn("encoded-1234");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });
        when(exporterAgentRepository.save(any(ExporterAgent.class))).thenAnswer(inv -> inv.getArgument(0));

        RegisterAgentRequestDto req = new RegisterAgentRequestDto(
                null, "Akash", null, "Kamble", "9876543210", null, null, AppLanguage.ENGLISH);

        RegisterAgentResponseDto resp = userService.registerAgent(exporter.getUserId(), req);

        assertFalse(resp.linkedExisting());
        assertEquals("1234", resp.defaultMpin());
        assertEquals("MPEDA-MOB-AG-2026-99999", resp.userId());
        assertEquals(exporter.getUserId(), resp.exporterUserId());
        verify(exporterAgentRepository).save(any(ExporterAgent.class));
    }

    @Test
    void getAgentsByExporter_returnsMappedAgents() {
        User exporter = userWithRole("MPEDA-MOB-EX-2026-00001", "EXPORTER");
        User agent = userWithRole("MPEDA-MOB-AG-2026-72158", "AGENT");
        ExporterAgent mapping = ExporterAgent.builder()
                .exporterUserId(exporter.getUserId())
                .agentUserId(agent.getUserId())
                .isDeleted(false)
                .build();
        UserResponseDto dto = new UserResponseDto(
                agent.getId(), agent.getUserId(), agent.getFirstName(), null, agent.getLastName(),
                agent.getFullName(), agent.getEmail(), false, agent.getMobileNumber(), true,
                Set.of("AGENT"), null, null, null, null, null, agent.getStatus(), null, null, null, null);

        when(userRepository.findByUserIdOrEmailOrMobileNumber(exporter.getUserId(), exporter.getUserId(), exporter.getUserId()))
                .thenReturn(Optional.of(exporter));
        when(exporterAgentRepository.findByExporterUserIdAndIsDeletedFalse(exporter.getUserId()))
                .thenReturn(List.of(mapping));
        when(userRepository.findByUserIdInOrderByCreatedAtDesc(List.of(agent.getUserId())))
                .thenReturn(List.of(agent));
        when(userMapper.toResponseDto(agent)).thenReturn(dto);

        List<UserResponseDto> result = userService.getAgentsByExporter(exporter.getUserId());

        assertEquals(1, result.size());
        assertEquals(agent.getUserId(), result.get(0).userId());
    }

    @Test
    void getAllAgents_returnsAllAgentDtos() {
        User agent = userWithRole("MPEDA-MOB-AG-2026-40123", "AGENT");
        UserResponseDto dto = new UserResponseDto(
                agent.getId(), agent.getUserId(), agent.getFirstName(), null, agent.getLastName(),
                agent.getFullName(), agent.getEmail(), false, agent.getMobileNumber(), true,
                Set.of("AGENT"), null, null, null, null, null, agent.getStatus(), null, null, null, null);

        when(userRepository.findByUserRoles_Role_Name("AGENT")).thenReturn(List.of(agent));
        when(userMapper.toResponseDto(agent)).thenReturn(dto);

        List<UserResponseDto> result = userService.getAllAgents();

        assertEquals(1, result.size());
        assertEquals(agent.getUserId(), result.get(0).userId());
    }

    @Test
    void getAgentsByExporterId_adminCanFetchAnyExporterAgents() {
        User exporter = userWithRole("MPEDA-MOB-EX-2026-56708", "EXPORTER");
        User agent = userWithRole("MPEDA-MOB-AG-2026-40123", "AGENT");
        ExporterAgent mapping = ExporterAgent.builder()
                .exporterUserId(exporter.getUserId())
                .agentUserId(agent.getUserId())
                .isDeleted(false)
                .build();

        when(userRepository.findById(exporter.getId())).thenReturn(Optional.of(exporter));
        when(exporterAgentRepository.findByExporterUserIdAndIsDeletedFalse(exporter.getUserId()))
                .thenReturn(List.of(mapping));
        when(userRepository.findByUserIdInOrderByCreatedAtDesc(List.of(agent.getUserId())))
                .thenReturn(List.of(agent));

        ExporterAgentsResponseDto result = userService.getAgentsByExporterId(exporter.getId(), "MPEDA-MOB-AD-2026-00001", true);

        assertEquals(exporter.getId(), result.exporterId());
        assertEquals(exporter.getUserId(), result.exporter().userId());
        assertEquals("EXPORTER", result.exporter().role());
        assertEquals(1, result.totalAgents());
        assertEquals(agent.getId(), result.agents().get(0).id());
        assertEquals(agent.getUserId(), result.agents().get(0).userId());
    }

    @Test
    void getAgentsByExporterId_exporterCannotFetchAnotherExportersAgents() {
        User targetExporter = userWithRole("MPEDA-MOB-EX-2026-56708", "EXPORTER");
        User callerExporter = userWithRole("MPEDA-MOB-EX-2026-99999", "EXPORTER");

        when(userRepository.findById(targetExporter.getId())).thenReturn(Optional.of(targetExporter));
        when(userRepository.findByUserIdOrEmailOrMobileNumber(callerExporter.getUserId(), callerExporter.getUserId(), callerExporter.getUserId()))
                .thenReturn(Optional.of(callerExporter));

        assertThrows(AccessDeniedException.class,
                () -> userService.getAgentsByExporterId(targetExporter.getId(), callerExporter.getUserId(), false));
    }

    private static User userWithRole(String userId, String roleName) {
        Role role = Role.builder().id(UUID.randomUUID()).name(roleName).isActive(true).build();
        User user = User.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .firstName("Test")
                .lastName(roleName)
                .mobileNumber("9000000000")
                .status(UserStatus.ACTIVE)
                .mobileVerified(true)
                .build();
        user.addRole(role);
        return user;
    }
}
