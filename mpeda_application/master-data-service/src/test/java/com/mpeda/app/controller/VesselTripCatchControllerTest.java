package com.mpeda.app.controller;

import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.VesselTripCatchSummaryResponse;
import com.mpeda.app.dto.response.VesselTripSummaryDto;
import com.mpeda.app.entity.enums.VesselStatus;
import com.mpeda.app.service.VesselService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VesselTripCatchControllerTest {

    @Mock
    private VesselService vesselService;

    @InjectMocks
    private VesselController vesselController;

    private UUID vesselId;
    private UUID tripId;
    private VesselTripCatchSummaryResponse mockSummaryResponse;

    @BeforeEach
    void setUp() {
        vesselId = UUID.randomUUID();
        tripId = UUID.randomUUID();

        VesselTripSummaryDto tripDto = VesselTripSummaryDto.builder()
                .tripId(tripId)
                .tripNo("TRP-2026-0002")
                .status("ACTIVE")
                .departureAt(OffsetDateTime.now())
                .catchRecordCount(18L)
                .build();

        mockSummaryResponse = VesselTripCatchSummaryResponse.builder()
                .vesselId(vesselId)
                .registrationNo("IND-TN-15-MM-2478")
                .name("St. Mary II")
                .status(VesselStatus.ACTIVE)
                .totalTrips(18L)
                .totalCatchRecords(18L)
                .totalCertificates(16L)
                .trips(List.of(tripDto))
                .build();
    }

    @Test
    @DisplayName("GET /api/v1/vessels/{id}/trip-catch-summary returns aggregated stats")
    void testGetVesselTripCatchSummary() {
        when(vesselService.getVesselTripCatchSummary(vesselId, null)).thenReturn(mockSummaryResponse);

        ResponseEntity<ApiResponse<VesselTripCatchSummaryResponse>> responseEntity =
                vesselController.getVesselTripCatchSummary(vesselId, null);

        assertNotNull(responseEntity);
        assertEquals(200, responseEntity.getStatusCode().value());
        ApiResponse<VesselTripCatchSummaryResponse> body = responseEntity.getBody();
        assertNotNull(body);
        assertTrue(body.isSuccess());
        assertEquals(18L, body.getData().getTotalTrips());
        assertEquals(18L, body.getData().getTotalCatchRecords());
        assertEquals(16L, body.getData().getTotalCertificates());
        assertEquals(1, body.getData().getTrips().size());

        verify(vesselService).getVesselTripCatchSummary(vesselId, null);
    }

    @Test
    @DisplayName("GET /api/v1/vessels/{id}/trips/{tripId}/catch-summary returns trip-level catch stats")
    void testGetTripCatchSummary() {
        VesselTripSummaryDto singleTrip = mockSummaryResponse.getTrips().get(0);
        when(vesselService.getTripCatchSummary(vesselId, tripId)).thenReturn(singleTrip);

        ResponseEntity<ApiResponse<VesselTripSummaryDto>> responseEntity =
                vesselController.getTripCatchSummary(vesselId, tripId);

        assertNotNull(responseEntity);
        assertEquals(200, responseEntity.getStatusCode().value());
        ApiResponse<VesselTripSummaryDto> body = responseEntity.getBody();
        assertNotNull(body);
        assertTrue(body.isSuccess());
        assertEquals(tripId, body.getData().getTripId());
        assertEquals(18L, body.getData().getCatchRecordCount());

        verify(vesselService).getTripCatchSummary(vesselId, tripId);
    }
}

