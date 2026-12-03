package com.mpeda.app.controller;

import com.mpeda.app.config.SecurityConfig;
import com.mpeda.app.dto.response.HarbourDetailsDto;
import com.mpeda.app.dto.response.UserResponseDto;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.repository.UserRepository;
import com.mpeda.app.security.JwtAuthenticationFilter;
import com.mpeda.app.security.JwtService;
import com.mpeda.app.service.interfaces.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class AuthControllerMeTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @WithMockUser(username = "MPEDA-MOB-AG-2026-00001", roles = {"AGENT"})
    void getCurrentUserProfile_returnsHomePortIdAndHomePortDetailsObject() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID harbourId = UUID.randomUUID();

        HarbourDetailsDto harbourDetails = new HarbourDetailsDto(
                harbourId,
                "HBR-COCHIN-01",
                "Cochin Fisheries Harbour",
                "Kerala",
                "INDIA",
                new BigDecimal("9.9312330"),
                new BigDecimal("76.2673040"),
                true
        );

        UserResponseDto profile = new UserResponseDto(
                userId,
                "MPEDA-MOB-AG-2026-00001",
                "Agent",
                null,
                "User",
                "Agent User",
                "agent@test.com",
                false,
                "9876543210",
                true,
                Set.of("AGENT"),
                null,
                harbourId.toString(),
                harbourDetails,
                "Harbour Road, Kochi",
                null,
                UserStatus.ACTIVE,
                "en",
                "APPROVED",
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(userService.getUserProfile("MPEDA-MOB-AG-2026-00001")).thenReturn(profile);

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.homePort").value(harbourId.toString()))
                .andExpect(jsonPath("$.data.homePortDetails.id").value(harbourId.toString()))
                .andExpect(jsonPath("$.data.homePortDetails.code").value("HBR-COCHIN-01"))
                .andExpect(jsonPath("$.data.homePortDetails.name").value("Cochin Fisheries Harbour"))
                .andExpect(jsonPath("$.data.homePortDetails.state").value("Kerala"))
                .andExpect(jsonPath("$.data.homePortDetails.country").value("INDIA"))
                .andExpect(jsonPath("$.data.homePortDetails.active").value(true));
    }
}
