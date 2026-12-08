package com.mpeda.app.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.dto.catchlot.CatchLotResponse;
import com.mpeda.app.dto.catchlot.CreateCatchLotRequest;
import com.mpeda.app.dto.catchlot.TripCatchLotsResponse;
import com.mpeda.app.enums.LotStatus;
import com.mpeda.app.exception.GlobalExceptionHandler;
import com.mpeda.app.sevice.CatchLotService;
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
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CatchLotControllerTest {

    @Mock
    private CatchLotService catchLotService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().findAndRegisterModules();
        mockMvc = MockMvcBuilders.standaloneSetup(new CatchLotController(catchLotService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void generateCatchLots_returnsCreatedList() throws Exception {
        UUID lotId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 7, 12, 0, 0, 0, ZoneOffset.UTC);

        CatchLotResponse resp = CatchLotResponse.builder()
                .id(lotId)
                .lotNo("CLOT-20261207-AABBCCDD")
                .vesselId(vesselId)
                .vesselData(Map.of("vesselId", vesselId.toString()))
                .tripId(tripId)
                .tripData(Map.of("tripId", tripId.toString()))
                .speciesId(speciesId)
                .speciesName("Yellowfin Tuna")
                .quantity(new BigDecimal("824.500"))
                .unit("KG")
                .buyerId(buyerId)
                .sellerId(sellerId)
                .vesselOwner("R. Menon")
                .date(now)
                .status(LotStatus.CREATED)
                .createdAt(now)
                .updatedAt(now)
                .build();

        when(catchLotService.generateCatchLots(anyList())).thenReturn(List.of(resp));

        List<CreateCatchLotRequest> payload = List.of(
                CreateCatchLotRequest.builder()
                        .vesselId(vesselId)
                        .tripId(tripId)
                        .speciesId(speciesId)
                        .quantity(new BigDecimal("824.500"))
                        .buyerId(buyerId)
                        .sellerId(sellerId)
                        .vesselOwner("R. Menon")
                        .date(now)
                        .build()
        );

        mockMvc.perform(post("/api/v1/catch-lots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].id").value(lotId.toString()))
                .andExpect(jsonPath("$[0].speciesName").value("Yellowfin Tuna"))
                .andExpect(jsonPath("$[0].vesselOwner").value("R. Menon"))
                .andExpect(jsonPath("$[0].status").value("CREATED"));
    }

    @Test
    void getLotsByTripId_returnsOk() throws Exception {
        UUID tripId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        UUID lotId = UUID.randomUUID();

        TripCatchLotsResponse response = TripCatchLotsResponse.builder()
                .tripId(tripId)
                .agentId(agentId)
                .totalLots(1)
                .totalQuantity(new BigDecimal("824.500"))
                .lots(List.of(CatchLotResponse.builder()
                        .id(lotId)
                        .lotNo("CLOT-20261207-AABBCCDD")
                        .tripId(tripId)
                        .buyerId(agentId)
                        .quantity(new BigDecimal("824.500"))
                        .status(LotStatus.CREATED)
                        .build()))
                .build();

        when(catchLotService.getLotsByTripId(tripId, agentId)).thenReturn(response);

        mockMvc.perform(get("/api/v1/catch-lots/trip/{tripId}", tripId)
                        .param("agentId", agentId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripId").value(tripId.toString()))
                .andExpect(jsonPath("$.agentId").value(agentId.toString()))
                .andExpect(jsonPath("$.totalLots").value(1))
                .andExpect(jsonPath("$.lots[0].id").value(lotId.toString()));
    }
}
