package com.mpeda.app.controller;

import com.mpeda.app.dto.procurement.VarianceReasonResponse;
import com.mpeda.app.exception.GlobalExceptionHandler;
import com.mpeda.app.sevice.VarianceReasonService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class VarianceReasonControllerTest {

    @Mock
    private VarianceReasonService varianceReasonService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new VarianceReasonController(varianceReasonService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getAllReasons_returnsOkList() throws Exception {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        when(varianceReasonService.getAllReasons()).thenReturn(List.of(
                new VarianceReasonResponse(id1, "Moisture / ice loss"),
                new VarianceReasonResponse(id2, "Water drainage")
        ));

        mockMvc.perform(get("/api/v1/variance-reasons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id1.toString()))
                .andExpect(jsonPath("$[0].reason").value("Moisture / ice loss"))
                .andExpect(jsonPath("$[1].id").value(id2.toString()))
                .andExpect(jsonPath("$[1].reason").value("Water drainage"));
    }
}
