package com.mpeda.app.controller;

import com.mpeda.app.dto.CatchResponse;
import com.mpeda.app.dto.TripCatchesResponse;
import com.mpeda.app.enums.CatchStatus;
import com.mpeda.app.exception.GlobalExceptionHandler;
import com.mpeda.app.sevice.CatchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CatchControllerTripTest {

    @Mock
    private CatchService catchService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CatchController(catchService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getCatchesByTrip_returnsTripSummaryAndSpeciesDetails() throws Exception {
        UUID tripId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();

        TripCatchesResponse response = TripCatchesResponse.builder()
                .tripId(tripId)
                .totalRecords(1)
                .totalQuantity(new BigDecimal("15.500"))
                .speciesDetails(List.of(CatchResponse.builder()
                        .id(catchId)
                        .tripId(tripId)
                        .speciesId(speciesId)
                        .speciesName("Indian Mackerel")
                        .quantity(new BigDecimal("15.500"))
                        .unit("KG")
                        .status(CatchStatus.SUBMITTED)
                        .build()))
                .build();

        when(catchService.getCatchesByTrip(tripId, null, null)).thenReturn(response);

        mockMvc.perform(get("/api/v1/catches/trip/{tripId}", tripId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripId").value(tripId.toString()))
                .andExpect(jsonPath("$.totalRecords").value(1))
                .andExpect(jsonPath("$.totalQuantity").value(15.5))
                .andExpect(jsonPath("$.speciesDetails[0].id").value(catchId.toString()))
                .andExpect(jsonPath("$.speciesDetails[0].speciesId").value(speciesId.toString()))
                .andExpect(jsonPath("$.speciesDetails[0].speciesName").value("Indian Mackerel"));

        verify(catchService).getCatchesByTrip(tripId, null, null);
    }

    @Test
    void getCatchesByTrip_forwardsOptionalHaulIdAndStatus() throws Exception {
        UUID tripId = UUID.randomUUID();
        UUID haulId = UUID.randomUUID();

        TripCatchesResponse empty = TripCatchesResponse.builder()
                .tripId(tripId)
                .totalRecords(0)
                .totalQuantity(new BigDecimal("0.000"))
                .speciesDetails(List.of())
                .build();

        when(catchService.getCatchesByTrip(tripId, haulId, CatchStatus.VALIDATED)).thenReturn(empty);

        mockMvc.perform(get("/api/v1/catches/trip/{tripId}", tripId)
                        .param("haulId", haulId.toString())
                        .param("status", "VALIDATED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripId").value(tripId.toString()))
                .andExpect(jsonPath("$.totalRecords").value(0))
                .andExpect(jsonPath("$.speciesDetails").isEmpty());

        verify(catchService).getCatchesByTrip(tripId, haulId, CatchStatus.VALIDATED);
    }

    @Test
    void getCatchesByTrip_invalidUuid_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/catches/trip/{tripId}", "not-a-uuid"))
                .andExpect(status().isBadRequest());
    }
}
