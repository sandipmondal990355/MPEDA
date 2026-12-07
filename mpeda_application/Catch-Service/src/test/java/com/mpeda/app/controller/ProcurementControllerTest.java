package com.mpeda.app.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.dto.procurement.CreateProcurementRequest;
import com.mpeda.app.dto.procurement.ProcurementResponse;
import com.mpeda.app.dto.procurement.VesselTripProcurementsResponse;
import com.mpeda.app.enums.ProcurementStatus;
import com.mpeda.app.exception.GlobalExceptionHandler;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.sevice.ProcurementService;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProcurementControllerTest {

    @Mock
    private ProcurementService procurementService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().findAndRegisterModules();
        mockMvc = MockMvcBuilders.standaloneSetup(new ProcurementController(procurementService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createProcurement_returnsCreatedWithLockMetadata() throws Exception {
        UUID procurementId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 7, 12, 0, 0, 0, ZoneOffset.UTC);

        ProcurementResponse response = ProcurementResponse.builder()
                .id(procurementId)
                .buyerId(buyerId)
                .sellerId(sellerId)
                .speciesId(speciesId)
                .speciesName("Yellowfin Tuna")
                .vesselId(vesselId)
                .tripId(tripId)
                .catchId(catchId)
                .estimatedWeightByCaptain(new BigDecimal("1000.000"))
                .actualWeight(new BigDecimal("824.500"))
                .variance(new BigDecimal("-175.500"))
                .availableQuantity(new BigDecimal("175.500"))
                .remarks("Moisture / ice loss")
                .status(ProcurementStatus.RESERVED)
                .locked(true)
                .lockedAt(now)
                .lockedUntil(now.plusMinutes(30))
                .build();

        when(procurementService.createProcurement(any(CreateProcurementRequest.class))).thenReturn(response);

        CreateProcurementRequest request = CreateProcurementRequest.builder()
                .buyerId(buyerId)
                .sellerId(sellerId)
                .speciesId(speciesId)
                .vesselId(vesselId)
                .tripId(tripId)
                .catchId(catchId)
                .estimatedWeightByCaptain(new BigDecimal("1000.000"))
                .actualWeight(new BigDecimal("824.500"))
                .availableQuantity(new BigDecimal("175.500"))
                .remarks("Moisture / ice loss")
                .build();

        mockMvc.perform(post("/api/v1/procurements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(procurementId.toString()))
                .andExpect(jsonPath("$.speciesName").value("Yellowfin Tuna"))
                .andExpect(jsonPath("$.status").value("RESERVED"))
                .andExpect(jsonPath("$.locked").value(true))
                .andExpect(jsonPath("$.variance").value(-175.5));
    }

    @Test
    void createProcurement_missingRequiredFields_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/procurements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    @Test
    void getProcurementsByVesselAndTrip_returnsAggregatedList() throws Exception {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID procurementId = UUID.randomUUID();

        VesselTripProcurementsResponse response = VesselTripProcurementsResponse.builder()
                .vesselId(vesselId)
                .tripId(tripId)
                .totalRecords(1)
                .totalEstimatedWeight(new BigDecimal("1000.000"))
                .totalActualWeight(new BigDecimal("950.000"))
                .totalVariance(new BigDecimal("-50.000"))
                .procurements(List.of(ProcurementResponse.builder()
                        .id(procurementId)
                        .vesselId(vesselId)
                        .tripId(tripId)
                        .buyerId(buyerId)
                        .status(ProcurementStatus.RESERVED)
                        .locked(true)
                        .build()))
                .build();

        when(procurementService.getProcurementsByVesselAndTrip(vesselId, tripId, ProcurementStatus.RESERVED, buyerId))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/procurements/vessel/{vesselId}/trip/{tripId}", vesselId, tripId)
                        .param("status", "RESERVED")
                        .param("buyerId", buyerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vesselId").value(vesselId.toString()))
                .andExpect(jsonPath("$.tripId").value(tripId.toString()))
                .andExpect(jsonPath("$.totalRecords").value(1))
                .andExpect(jsonPath("$.totalVariance").value(-50.0))
                .andExpect(jsonPath("$.procurements[0].id").value(procurementId.toString()));

        verify(procurementService).getProcurementsByVesselAndTrip(vesselId, tripId, ProcurementStatus.RESERVED, buyerId);
    }

    @Test
    void getProcurementByTripVesselAndId_returnsRecordOr404() throws Exception {
        UUID tripId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID procurementId = UUID.randomUUID();

        ProcurementResponse response = ProcurementResponse.builder()
                .id(procurementId)
                .tripId(tripId)
                .vesselId(vesselId)
                .status(ProcurementStatus.CONFIRMED)
                .locked(false)
                .build();

        when(procurementService.getProcurementByTripVesselAndId(tripId, vesselId, procurementId))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/procurements/trip/{tripId}/vessel/{vesselId}/{procurementId}",
                        tripId, vesselId, procurementId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(procurementId.toString()))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.locked").value(false));

        UUID missingId = UUID.randomUUID();
        when(procurementService.getProcurementByTripVesselAndId(tripId, vesselId, missingId))
                .thenThrow(new ResourceNotFoundException("Procurement not found"));

        mockMvc.perform(get("/api/v1/procurements/trip/{tripId}/vessel/{vesselId}/{procurementId}",
                        tripId, vesselId, missingId))
                .andExpect(status().isNotFound());
    }

    @Test
    void getProcurementByTripVesselAndId_invalidUuid_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/procurements/trip/{tripId}/vessel/{vesselId}/{procurementId}",
                        "bad-uuid", UUID.randomUUID(), UUID.randomUUID()))
                .andExpect(status().isBadRequest());
    }
}
