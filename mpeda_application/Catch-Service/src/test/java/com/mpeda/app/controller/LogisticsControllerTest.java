package com.mpeda.app.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.dto.logistics.AssignTransportationRequest;
import com.mpeda.app.dto.logistics.LogisticsResponse;
import com.mpeda.app.enums.TransportationStatus;
import com.mpeda.app.exception.GlobalExceptionHandler;
import com.mpeda.app.sevice.LogisticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class LogisticsControllerTest {

    @Mock
    private LogisticsService logisticsService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().findAndRegisterModules();
        mockMvc = MockMvcBuilders.standaloneSetup(new LogisticsController(logisticsService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void assignTransportation_returnsCreated() throws Exception {
        UUID id = UUID.randomUUID();
        UUID exporterId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID plantId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 23, 10, 30, 0, 0, ZoneOffset.UTC);

        LogisticsResponse response = LogisticsResponse.builder()
                .id(id)
                .exporterId(exporterId)
                .exporterName("Oceanic Marine Exports Pvt Ltd")
                .mobileNumber("9876543210")
                .vehicleId(vehicleId)
                .registrationNumber("KL-07-CD-4521")
                .vehicleDetails("Refrigerated Insulated Truck")
                .plantId(plantId)
                .plantAddress("Plot 12, Willingdon Island, Kochi")
                .lots(List.of("LOT-20261209-301DA56D"))
                .dateTime(now)
                .agentId(agentId)
                .status(TransportationStatus.ASSIGNED)
                .createdAt(now)
                .updatedAt(now)
                .build();

        when(logisticsService.assignTransportation(any(AssignTransportationRequest.class))).thenReturn(response);

        AssignTransportationRequest payload = AssignTransportationRequest.builder()
                .exporterId(exporterId)
                .exporterName("Oceanic Marine Exports Pvt Ltd")
                .mobileNumber("9876543210")
                .vehicleId(vehicleId)
                .registrationNumber("KL-07-CD-4521")
                .vehicleDetails("Refrigerated Insulated Truck")
                .plantId(plantId)
                .plantAddress("Plot 12, Willingdon Island, Kochi")
                .lots(List.of("LOT-20261209-301DA56D"))
                .dateTime(now)
                .agentId(agentId)
                .status(TransportationStatus.ASSIGNED)
                .build();

        mockMvc.perform(post("/api/v1/logistics/assign-transportation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.lots[0]").value("LOT-20261209-301DA56D"));
    }
}
