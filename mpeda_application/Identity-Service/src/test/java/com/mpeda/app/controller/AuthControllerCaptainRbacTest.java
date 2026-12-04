package com.mpeda.app.controller;

import com.mpeda.app.config.SecurityConfig;
import com.mpeda.app.dto.request.UpdateCaptainRequestDto;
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
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class AuthControllerCaptainRbacTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private JwtService jwtService;

    private final UUID captainId = UUID.randomUUID();

    private UserResponseDto sampleCaptainDto() {
        return new UserResponseDto(
                captainId,
                "MPEDA-MOB-CP-2026-00002",
                "Suresh",
                null,
                "Nair",
                "Suresh Nair",
                null,
                false,
                "9876543210",
                false,
                Set.of("CAPTAIN"),
                null,
                null,
                null,
                "Kochi Harbour",
                null,
                UserStatus.ACTIVE,
                "en",
                "APPROVED",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }

    @Test
    void getMyCaptains_unauthenticated_isForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/auth/captains"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "MPEDA-MOB-CP-2026-00002", roles = {"CAPTAIN"})
    void getMyCaptains_nonVesselOperatorRole_isForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/auth/captains"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "MPEDA-MOB-VO-2026-00001", roles = {"VESSEL_OPERATOR"})
    void getMyCaptains_vesselOperatorRole_returnsOk() throws Exception {
        when(userService.getCaptainsByOwner("MPEDA-MOB-VO-2026-00001"))
                .thenReturn(List.of(sampleCaptainDto()));

        mockMvc.perform(get("/api/v1/auth/captains"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].userId").value("MPEDA-MOB-CP-2026-00002"));
    }

    @Test
    void updateCaptain_unauthenticated_isForbidden() throws Exception {
        mockMvc.perform(put("/api/v1/auth/captains/{captainId}", captainId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Suresh",
                                  "lastName": "Nair",
                                  "mobileNumber": "9876543210"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "MPEDA-MOB-AG-2026-00003", roles = {"AGENT"})
    void updateCaptain_nonVesselOperatorRole_isForbidden() throws Exception {
        mockMvc.perform(put("/api/v1/auth/captains/{captainId}", captainId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Suresh",
                                  "lastName": "Nair",
                                  "mobileNumber": "9876543210"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "MPEDA-MOB-VO-2026-00001", roles = {"VESSEL_OPERATOR"})
    void updateCaptain_vesselOperatorRole_returnsOk() throws Exception {
        when(userService.updateCaptain(eq("MPEDA-MOB-VO-2026-00001"), eq(captainId), any(UpdateCaptainRequestDto.class)))
                .thenReturn(sampleCaptainDto());

        mockMvc.perform(put("/api/v1/auth/captains/{captainId}", captainId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Suresh",
                                  "lastName": "Nair",
                                  "mobileNumber": "9876543210",
                                  "address": "Kochi Harbour"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.firstName").value("Suresh"));
    }

    @Test
    @WithMockUser(username = "MPEDA-MOB-VO-2026-00001", roles = {"VESSEL_OPERATOR"})
    void updateCaptain_invalidPayload_returnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/v1/auth/captains/{captainId}", captainId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "",
                                  "lastName": "Nair",
                                  "mobileNumber": "123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName").exists())
                .andExpect(jsonPath("$.fieldErrors.mobileNumber").exists());
    }

    @Test
    void deleteCaptain_unauthenticated_isForbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/auth/captains/{captainId}", captainId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "MPEDA-MOB-CP-2026-00002", roles = {"CAPTAIN"})
    void deleteCaptain_nonVesselOperatorRole_isForbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/auth/captains/{captainId}", captainId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "MPEDA-MOB-VO-2026-00001", roles = {"VESSEL_OPERATOR"})
    void deleteCaptain_vesselOperatorRole_returnsOk() throws Exception {
        doNothing().when(userService).deleteCaptain("MPEDA-MOB-VO-2026-00001", captainId);

        mockMvc.perform(delete("/api/v1/auth/captains/{captainId}", captainId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Captain deleted successfully"));
    }
}
