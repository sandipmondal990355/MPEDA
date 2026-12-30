package com.mpeda.app.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.dto.logistics.AssignTransportationRequest;
import com.mpeda.app.dto.logistics.CreateLogisticLotStatusRequest;
import com.mpeda.app.dto.logistics.LogisticLotStatusResponse;
import com.mpeda.app.dto.logistics.LogisticsLotItem;
import com.mpeda.app.dto.logistics.LogisticsResponse;
import com.mpeda.app.dto.logistics.UpdateLogisticLotStatusRequest;
import com.mpeda.app.enums.LogisticsLotStatus;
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

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
                .logisticId(id)
                .exporterId(exporterId)
                .exporterName("Oceanic Marine Exports Pvt Ltd")
                .mobileNumber("9876543210")
                .vehicleId(vehicleId)
                .registrationNumber("KL-07-CD-4521")
                .vehicleDetails("Refrigerated Insulated Truck")
                .plantId(plantId)
                .plantAddress("Plot 12, Willingdon Island, Kochi")
                .lots(List.of(new LogisticsLotItem("LOT-20261209-301DA56D", LogisticsLotStatus.IN_TRANSIT)))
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
                .lots(List.of(new LogisticsLotItem("LOT-20261209-301DA56D", LogisticsLotStatus.IN_TRANSIT)))
                .dateTime(now)
                .agentId(agentId)
                .status(TransportationStatus.ASSIGNED)
                .build();

        mockMvc.perform(post("/api/v1/logistics/assign-transportation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.logisticId").value(id.toString()))
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.lots[0].lotId").value("LOT-20261209-301DA56D"))
                .andExpect(jsonPath("$.lots[0].status").value("IN_TRANSIT"));
    }

    @Test
    void createLotStatuses_returnsCreated() throws Exception {
        UUID id = UUID.randomUUID();
        UUID logisticId = UUID.randomUUID();
        UUID exporterId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();

        LogisticLotStatusResponse response = LogisticLotStatusResponse.builder()
                .id(id)
                .logisticId(logisticId)
                .exporterId(exporterId)
                .agentId(agentId)
                .lotId("LOT-20261209-301DA56D")
                .acceptedQuantity(new BigDecimal("250.500"))
                .status(LogisticsLotStatus.EXPORTER_ACCEPTED)
                .build();

        when(logisticsService.createLotStatuses(any(CreateLogisticLotStatusRequest.class)))
                .thenReturn(List.of(response));

        CreateLogisticLotStatusRequest payload = CreateLogisticLotStatusRequest.builder()
                .logisticId(logisticId)
                .lots(List.of(CreateLogisticLotStatusRequest.LotStatusEntry.builder()
                        .lotId("LOT-20261209-301DA56D")
                        .acceptedQuantity(new BigDecimal("250.500"))
                        .status(LogisticsLotStatus.EXPORTER_ACCEPTED)
                        .build()))
                .build();

        mockMvc.perform(post("/api/v1/logistics/lot-status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].id").value(id.toString()))
                .andExpect(jsonPath("$[0].logisticId").value(logisticId.toString()))
                .andExpect(jsonPath("$[0].lotId").value("LOT-20261209-301DA56D"))
                .andExpect(jsonPath("$[0].status").value("EXPORTER_ACCEPTED"));
    }

    @Test
    void updateLotStatus_returnsOk() throws Exception {
        UUID id = UUID.randomUUID();
        UUID logisticId = UUID.randomUUID();

        LogisticLotStatusResponse response = LogisticLotStatusResponse.builder()
                .id(id)
                .logisticId(logisticId)
                .lotId("LOT-20261209-301DA56D")
                .status(LogisticsLotStatus.AGENT_ACCEPTED)
                .build();

        when(logisticsService.updateLotStatus(eq("LOT-20261209-301DA56D"), any(UpdateLogisticLotStatusRequest.class)))
                .thenReturn(response);

        UpdateLogisticLotStatusRequest payload = UpdateLogisticLotStatusRequest.builder()
                .status(LogisticsLotStatus.AGENT_ACCEPTED)
                .build();

        mockMvc.perform(put("/api/v1/logistics/lot-status/{lotId}", "LOT-20261209-301DA56D")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.lotId").value("LOT-20261209-301DA56D"))
                .andExpect(jsonPath("$.status").value("AGENT_ACCEPTED"));
    }
}
