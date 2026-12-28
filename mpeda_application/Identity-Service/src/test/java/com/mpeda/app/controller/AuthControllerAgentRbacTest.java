package com.mpeda.app.controller;

import com.mpeda.app.config.SecurityConfig;
import com.mpeda.app.dto.response.ExporterAgentsResponseDto;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class AuthControllerAgentRbacTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private JwtService jwtService;

    private final UUID exporterId = UUID.fromString("e2f82ea2-5a56-40df-9214-b6ddbfa32808");
    private final UUID agentId = UUID.fromString("7857d8f5-861e-492e-a065-55360c5c6263");

    private UserResponseDto sampleAgentDto() {
        return new UserResponseDto(
                agentId,
                "MPEDA-MOB-AG-2026-40123",
                "Rohan",
                null,
                "Patil",
                "Rohan Patil",
                null,
                false,
                "9876543210",
                true,
                Set.of("AGENT"),
                null,
                null,
                null,
                null,
                null,
                UserStatus.ACTIVE,
                "en",
                "APPROVED",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }

    private ExporterAgentsResponseDto sampleExporterAgentsResponse() {
        return new ExporterAgentsResponseDto(
                exporterId,
                new ExporterAgentsResponseDto.ExporterSummaryDto(
                        exporterId,
                        "MPEDA-MOB-EX-2026-56708",
                        "Mkaur",
                        "Kaur",
                        "Mkaur Kaur",
                        "8218603511",
                        "vikram.exporter@example.com",
                        UserStatus.ACTIVE,
                        "EXPORTER",
                        Set.of("EXPORTER")
                ),
                1,
                List.of(new ExporterAgentsResponseDto.AgentSummaryDto(
                        agentId,
                        "MPEDA-MOB-AG-2026-40123",
                        "Rohan Patil",
                        UserStatus.ACTIVE
                ))
        );
    }

    @Test
    void getAllAgents_unauthenticated_isForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/auth/agents"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "MPEDA-MOB-EX-2026-56708", roles = {"EXPORTER"})
    void getAllAgents_exporterRole_isForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/auth/agents"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "MPEDA-MOB-AD-2026-00001", roles = {"ADMIN"})
    void getAllAgents_adminRole_returnsOk() throws Exception {
        when(userService.getAllAgents()).thenReturn(List.of(sampleAgentDto()));

        mockMvc.perform(get("/api/v1/auth/agents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].userId").value("MPEDA-MOB-AG-2026-40123"));
    }

    @Test
    void getAgentsByExporterId_unauthenticated_isForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/auth/exporters/{exporterId}/agents", exporterId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "MPEDA-MOB-AG-2026-40123", roles = {"AGENT"})
    void getAgentsByExporterId_agentRole_isForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/auth/exporters/{exporterId}/agents", exporterId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "MPEDA-MOB-EX-2026-56708", roles = {"EXPORTER"})
    void getAgentsByExporterId_exporterRole_returnsOk() throws Exception {
        when(userService.getAgentsByExporterId(exporterId, "MPEDA-MOB-EX-2026-56708", false))
                .thenReturn(sampleExporterAgentsResponse());

        mockMvc.perform(get("/api/v1/auth/exporters/{exporterId}/agents", exporterId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.exporterId").value(exporterId.toString()))
                .andExpect(jsonPath("$.data.exporter.userId").value("MPEDA-MOB-EX-2026-56708"))
                .andExpect(jsonPath("$.data.exporter.role").value("EXPORTER"))
                .andExpect(jsonPath("$.data.totalAgents").value(1))
                .andExpect(jsonPath("$.data.agents[0].id").value(agentId.toString()))
                .andExpect(jsonPath("$.data.agents[0].fullName").value("Rohan Patil"));
    }

    @Test
    @WithMockUser(username = "MPEDA-MOB-AD-2026-00001", roles = {"ADMIN"})
    void getAgentsByExporterId_adminRole_returnsOk() throws Exception {
        when(userService.getAgentsByExporterId(exporterId, "MPEDA-MOB-AD-2026-00001", true))
                .thenReturn(sampleExporterAgentsResponse());

        mockMvc.perform(get("/api/v1/auth/exporters/{exporterId}/agents", exporterId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalAgents").value(1));
    }
}
