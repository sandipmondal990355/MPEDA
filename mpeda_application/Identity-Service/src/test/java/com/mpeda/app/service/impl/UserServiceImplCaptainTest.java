package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.UpdateCaptainRequestDto;
import com.mpeda.app.dto.response.UserResponseDto;
import com.mpeda.app.entity.DeletedUser;
import com.mpeda.app.entity.Language;
import com.mpeda.app.entity.Role;
import com.mpeda.app.entity.User;
import com.mpeda.app.entity.VesselOwnerCaptain;
import com.mpeda.app.enums.AppLanguage;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.exception.AccountStatusException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.exception.UserAlreadyExistsException;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplCaptainTest {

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

    private User vesselOwner;
    private User captain;
    private Language english;

    @BeforeEach
    void setUp() {
        english = Language.builder().id(UUID.randomUUID()).code("en").name("English").nativeName("English").isActive(true).build();

        Role ownerRole = Role.builder().id(UUID.randomUUID()).name("VESSEL_OPERATOR").isActive(true).build();
        vesselOwner = User.builder()
                .id(UUID.randomUUID())
                .userId("MPEDA-MOB-VO-2026-00001")
                .firstName("Rajesh")
                .lastName("Menon")
                .mobileNumber("9876500001")
                .status(UserStatus.ACTIVE)
                .language(english)
                .build();
        vesselOwner.addRole(ownerRole);

        Role captainRole = Role.builder().id(UUID.randomUUID()).name("CAPTAIN").isActive(true).build();
        captain = User.builder()
                .id(UUID.randomUUID())
                .userId("MPEDA-MOB-CP-2026-00002")
                .firstName("Suresh")
                .lastName("Nair")
                .mobileNumber("9876543210")
                .mobileVerified(true)
                .email("suresh@example.com")
                .emailVerified(true)
                .status(UserStatus.ACTIVE)
                .language(english)
                .build();
        captain.addRole(captainRole);
    }

    @Test
    void getCaptainsByOwner_returnsMappedCaptainsForOwner() {
        VesselOwnerCaptain mapping = VesselOwnerCaptain.builder()
                .ownerUserId(vesselOwner.getUserId())
                .captainUserId(captain.getUserId())
                .build();
        UserResponseDto captainDto = toDto(captain);

        when(userRepository.findByUserIdOrEmailOrMobileNumber(vesselOwner.getUserId(), vesselOwner.getUserId(), vesselOwner.getUserId()))
                .thenReturn(Optional.of(vesselOwner));
        when(vesselOwnerCaptainRepository.findByOwnerUserIdAndIsDeletedFalse(vesselOwner.getUserId()))
                .thenReturn(List.of(mapping));
        when(userRepository.findByUserIdInOrderByCreatedAtDesc(List.of(captain.getUserId())))
                .thenReturn(List.of(captain));
        when(userMapper.toResponseDto(captain)).thenReturn(captainDto);

        List<UserResponseDto> result = userService.getCaptainsByOwner(vesselOwner.getUserId());

        assertEquals(1, result.size());
        assertEquals(captain.getUserId(), result.get(0).userId());
    }

    @Test
    void getCaptainsByOwner_returnsEmptyListWhenNoCaptainsMapped() {
        when(userRepository.findByUserIdOrEmailOrMobileNumber(vesselOwner.getUserId(), vesselOwner.getUserId(), vesselOwner.getUserId()))
                .thenReturn(Optional.of(vesselOwner));
        when(vesselOwnerCaptainRepository.findByOwnerUserIdAndIsDeletedFalse(vesselOwner.getUserId()))
                .thenReturn(List.of());

        List<UserResponseDto> result = userService.getCaptainsByOwner(vesselOwner.getUserId());

        assertTrue(result.isEmpty());
        verify(userRepository, never()).findByUserIdInOrderByCreatedAtDesc(any());
    }

    @Test
    void getCaptainsByOwner_throwsWhenUserIsNotVesselOperator() {
        when(userRepository.findByUserIdOrEmailOrMobileNumber(captain.getUserId(), captain.getUserId(), captain.getUserId()))
                .thenReturn(Optional.of(captain));

        assertThrows(AccountStatusException.class, () -> userService.getCaptainsByOwner(captain.getUserId()));
    }

    @Test
    void updateCaptain_updatesDetailsWhenOwnedByVesselOperator() {
        Language hindi = Language.builder().id(UUID.randomUUID()).code("hi").name("Hindi").nativeName("हिन्दी").isActive(true).build();
        UpdateCaptainRequestDto request = new UpdateCaptainRequestDto(
                "Suresh",
                "Kumar",
                "Pillai",
                "9999988888",
                "new.captain@example.com",
                "Harbour Road, Kochi",
                AppLanguage.HINDI
        );

        when(userRepository.findByUserIdOrEmailOrMobileNumber(vesselOwner.getUserId(), vesselOwner.getUserId(), vesselOwner.getUserId()))
                .thenReturn(Optional.of(vesselOwner));
        when(userRepository.findById(captain.getId())).thenReturn(Optional.of(captain));
        when(vesselOwnerCaptainRepository.existsByOwnerUserIdAndCaptainUserIdAndIsDeletedFalse(vesselOwner.getUserId(), captain.getUserId()))
                .thenReturn(true);
        when(userRepository.existsByMobileNumber("9999988888")).thenReturn(false);
        when(userRepository.existsByEmail("new.captain@example.com")).thenReturn(false);
        when(languageRepository.findByCodeIgnoreCase("hi")).thenReturn(Optional.of(hindi));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userMapper.toResponseDto(any(User.class))).thenAnswer(inv -> toDto(inv.getArgument(0)));

        UserResponseDto updated = userService.updateCaptain(vesselOwner.getUserId(), captain.getId(), request);

        assertEquals("Kumar", updated.middleName());
        assertEquals("Pillai", updated.lastName());
        assertEquals("9999988888", updated.mobileNumber());
        assertFalse(captain.getMobileVerified());
        assertEquals("new.captain@example.com", updated.email());
        assertFalse(captain.getEmailVerified());
        assertEquals("Harbour Road, Kochi", updated.address());
        assertEquals("hi", updated.language());
    }

    @Test
    void updateCaptain_preservesVerificationWhenMobileAndEmailUnchanged() {
        UpdateCaptainRequestDto request = new UpdateCaptainRequestDto(
                "Suresh",
                "",
                "Nair",
                "9876543210",
                "suresh@example.com",
                null,
                null
        );

        when(userRepository.findByUserIdOrEmailOrMobileNumber(vesselOwner.getUserId(), vesselOwner.getUserId(), vesselOwner.getUserId()))
                .thenReturn(Optional.of(vesselOwner));
        when(userRepository.findById(captain.getId())).thenReturn(Optional.of(captain));
        when(vesselOwnerCaptainRepository.existsByOwnerUserIdAndCaptainUserIdAndIsDeletedFalse(vesselOwner.getUserId(), captain.getUserId()))
                .thenReturn(true);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userMapper.toResponseDto(any(User.class))).thenAnswer(inv -> toDto(inv.getArgument(0)));

        userService.updateCaptain(vesselOwner.getUserId(), captain.getId(), request);

        assertTrue(captain.getMobileVerified());
        assertTrue(captain.getEmailVerified());
        assertNull(captain.getMiddleName());
    }

    @Test
    void updateCaptain_throwsForbiddenWhenCaptainBelongsToAnotherOwner() {
        UpdateCaptainRequestDto request = new UpdateCaptainRequestDto(
                "Suresh", null, "Nair", "9876543210", null, null, null
        );

        when(userRepository.findByUserIdOrEmailOrMobileNumber(vesselOwner.getUserId(), vesselOwner.getUserId(), vesselOwner.getUserId()))
                .thenReturn(Optional.of(vesselOwner));
        when(userRepository.findById(captain.getId())).thenReturn(Optional.of(captain));
        when(vesselOwnerCaptainRepository.existsByOwnerUserIdAndCaptainUserIdAndIsDeletedFalse(vesselOwner.getUserId(), captain.getUserId()))
                .thenReturn(false);

        assertThrows(AccountStatusException.class,
                () -> userService.updateCaptain(vesselOwner.getUserId(), captain.getId(), request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateCaptain_throwsConflictWhenNewMobileAlreadyExists() {
        UpdateCaptainRequestDto request = new UpdateCaptainRequestDto(
                "Suresh", null, "Nair", "9111122222", null, null, null
        );

        when(userRepository.findByUserIdOrEmailOrMobileNumber(vesselOwner.getUserId(), vesselOwner.getUserId(), vesselOwner.getUserId()))
                .thenReturn(Optional.of(vesselOwner));
        when(userRepository.findById(captain.getId())).thenReturn(Optional.of(captain));
        when(vesselOwnerCaptainRepository.existsByOwnerUserIdAndCaptainUserIdAndIsDeletedFalse(vesselOwner.getUserId(), captain.getUserId()))
                .thenReturn(true);
        when(userRepository.existsByMobileNumber("9111122222")).thenReturn(true);

        assertThrows(UserAlreadyExistsException.class,
                () -> userService.updateCaptain(vesselOwner.getUserId(), captain.getId(), request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateCaptain_throwsNotFoundWhenTargetIsNotCaptain() {
        UpdateCaptainRequestDto request = new UpdateCaptainRequestDto(
                "Rajesh", null, "Menon", "9876500001", null, null, null
        );

        when(userRepository.findByUserIdOrEmailOrMobileNumber(vesselOwner.getUserId(), vesselOwner.getUserId(), vesselOwner.getUserId()))
                .thenReturn(Optional.of(vesselOwner));
        when(userRepository.findById(vesselOwner.getId())).thenReturn(Optional.of(vesselOwner));

        assertThrows(ResourceNotFoundException.class,
                () -> userService.updateCaptain(vesselOwner.getUserId(), vesselOwner.getId(), request));
    }

    @Test
    void deleteCaptain_archivesToDeletedUsersBeforeDeletingFromUsers() {
        LocalDateTime createdAt = LocalDateTime.now().minusDays(2);
        LocalDateTime updatedAt = LocalDateTime.now().minusDays(1);
        captain.setCreatedAt(createdAt);
        captain.setUpdatedAt(updatedAt);
        captain.setAddress("Kochi Harbour");
        captain.setRegistrationStatus("APPROVED");

        VesselOwnerCaptain mapping = VesselOwnerCaptain.builder()
                .id(UUID.randomUUID())
                .ownerUserId(vesselOwner.getUserId())
                .captainUserId(captain.getUserId())
                .isDeleted(false)
                .build();

        when(userRepository.findByUserIdOrEmailOrMobileNumber(vesselOwner.getUserId(), vesselOwner.getUserId(), vesselOwner.getUserId()))
                .thenReturn(Optional.of(vesselOwner));
        when(userRepository.findById(captain.getId())).thenReturn(Optional.of(captain));
        when(vesselOwnerCaptainRepository.findByOwnerUserIdAndCaptainUserIdAndIsDeletedFalse(vesselOwner.getUserId(), captain.getUserId()))
                .thenReturn(Optional.of(mapping));
        when(deletedUserRepository.saveAndFlush(any(DeletedUser.class))).thenAnswer(inv -> inv.getArgument(0));
        when(vesselOwnerCaptainRepository.saveAndFlush(any(VesselOwnerCaptain.class))).thenAnswer(inv -> inv.getArgument(0));

        userService.deleteCaptain(vesselOwner.getUserId(), captain.getId());

        ArgumentCaptor<DeletedUser> deletedCaptor = ArgumentCaptor.forClass(DeletedUser.class);
        InOrder order = inOrder(deletedUserRepository, vesselOwnerCaptainRepository, userRepository);
        order.verify(deletedUserRepository).saveAndFlush(deletedCaptor.capture());
        order.verify(vesselOwnerCaptainRepository).saveAndFlush(mapping);
        order.verify(userRepository).delete(captain);
        order.verify(userRepository).flush();

        verify(vesselOwnerCaptainRepository, never()).delete(any());
        assertTrue(mapping.getIsDeleted());

        DeletedUser archived = deletedCaptor.getValue();
        assertEquals(captain.getId(), archived.getId());
        assertEquals(captain.getUserId(), archived.getUserId());
        assertEquals(captain.getFirstName(), archived.getFirstName());
        assertEquals(captain.getLastName(), archived.getLastName());
        assertEquals(captain.getMobileNumber(), archived.getMobileNumber());
        assertEquals(captain.getEmail(), archived.getEmail());
        assertEquals(captain.getAddress(), archived.getAddress());
        assertEquals(captain.getStatus(), archived.getStatus());
        assertEquals(captain.getLanguage(), archived.getLanguage());
        assertEquals(createdAt, archived.getCreatedAt());
        assertEquals(updatedAt, archived.getUpdatedAt());
        assertEquals(vesselOwner.getUserId(), archived.getDeletedBy());
    }

    @Test
    void deleteCaptain_doesNotDeleteUserWhenArchiveFails() {
        VesselOwnerCaptain mapping = VesselOwnerCaptain.builder()
                .id(UUID.randomUUID())
                .ownerUserId(vesselOwner.getUserId())
                .captainUserId(captain.getUserId())
                .isDeleted(false)
                .build();

        when(userRepository.findByUserIdOrEmailOrMobileNumber(vesselOwner.getUserId(), vesselOwner.getUserId(), vesselOwner.getUserId()))
                .thenReturn(Optional.of(vesselOwner));
        when(userRepository.findById(captain.getId())).thenReturn(Optional.of(captain));
        when(vesselOwnerCaptainRepository.findByOwnerUserIdAndCaptainUserIdAndIsDeletedFalse(vesselOwner.getUserId(), captain.getUserId()))
                .thenReturn(Optional.of(mapping));
        when(deletedUserRepository.saveAndFlush(any(DeletedUser.class)))
                .thenThrow(new RuntimeException("Archive insert failed"));

        assertThrows(RuntimeException.class,
                () -> userService.deleteCaptain(vesselOwner.getUserId(), captain.getId()));

        verify(vesselOwnerCaptainRepository, never()).saveAndFlush(any());
        verify(vesselOwnerCaptainRepository, never()).delete(any());
        verify(userRepository, never()).delete(any());
    }

    @Test
    void deleteCaptain_throwsForbiddenWhenCaptainBelongsToAnotherOwner() {
        when(userRepository.findByUserIdOrEmailOrMobileNumber(vesselOwner.getUserId(), vesselOwner.getUserId(), vesselOwner.getUserId()))
                .thenReturn(Optional.of(vesselOwner));
        when(userRepository.findById(captain.getId())).thenReturn(Optional.of(captain));
        when(vesselOwnerCaptainRepository.findByOwnerUserIdAndCaptainUserIdAndIsDeletedFalse(vesselOwner.getUserId(), captain.getUserId()))
                .thenReturn(Optional.empty());

        assertThrows(AccountStatusException.class,
                () -> userService.deleteCaptain(vesselOwner.getUserId(), captain.getId()));

        verify(deletedUserRepository, never()).saveAndFlush(any());
        verify(userRepository, never()).delete(any());
    }

    @Test
    void deleteCaptain_throwsNotFoundWhenTargetIsNotCaptain() {
        when(userRepository.findByUserIdOrEmailOrMobileNumber(vesselOwner.getUserId(), vesselOwner.getUserId(), vesselOwner.getUserId()))
                .thenReturn(Optional.of(vesselOwner));
        when(userRepository.findById(vesselOwner.getId())).thenReturn(Optional.of(vesselOwner));

        assertThrows(ResourceNotFoundException.class,
                () -> userService.deleteCaptain(vesselOwner.getUserId(), vesselOwner.getId()));

        verify(deletedUserRepository, never()).saveAndFlush(any());
        verify(userRepository, never()).delete(any());
    }

    private UserResponseDto toDto(User u) {
        return new UserResponseDto(
                u.getId(),
                u.getUserId(),
                u.getFirstName(),
                u.getMiddleName(),
                u.getLastName(),
                u.getFullName(),
                u.getEmail(),
                u.getEmailVerified(),
                u.getMobileNumber(),
                u.getMobileVerified(),
                Set.of("CAPTAIN"),
                u.getRegistrationNumber(),
                u.getHomePort(),
                null,
                u.getAddress(),
                u.getOrganizationDetails(),
                u.getStatus(),
                u.getLanguage() != null ? u.getLanguage().getCode() : null,
                u.getRegistrationStatus(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }
}
