package com.mpeda.app.service;

import com.mpeda.app.client.CatchClient;
import com.mpeda.app.client.DocumentClient;
import com.mpeda.app.client.VesselTripClient;
import com.mpeda.app.dto.client.ExternalTripDto;
import com.mpeda.app.dto.response.VesselTripCatchSummaryResponse;
import com.mpeda.app.dto.response.VesselTripSummaryDto;
import com.mpeda.app.entity.VesselEntity;
import com.mpeda.app.entity.enums.VesselStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.VesselRepository;
import com.mpeda.app.service.impl.VesselServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VesselServiceTripCatchTest {

    @Mock
    private VesselRepository vesselRepository;

    @Mock
    private VesselTripClient vesselTripClient;

    @Mock
    private CatchClient catchClient;

    @Mock
    private DocumentClient documentClient;

    @InjectMocks
    private VesselServiceImpl vesselService;

    private UUID vesselId;
    private VesselEntity testVessel;
    private UUID tripId1;
    private UUID tripId2;
    private ExternalTripDto tripDto1;
    private ExternalTripDto tripDto2;

    @BeforeEach
    void setUp() {
        vesselId = UUID.randomUUID();
        tripId1 = UUID.randomUUID();
        tripId2 = UUID.randomUUID();

        testVessel = VesselEntity.builder()
                .id(vesselId)
                .name("St. Mary II")
                .registrationNo("IND-TN-15-MM-2478")
                .imoNo("IMO9876543")
                .flagCountry("INDIA")
                .size("14.8 m")
                .status(VesselStatus.ACTIVE)
                .ownerId(UUID.randomUUID())
                .build();

        tripDto1 = ExternalTripDto.builder()
                .id(tripId1)
                .tripNo("TRP-2026-0001")
                .vesselId(vesselId)
                .status("ACTIVE")
                .departureAt(OffsetDateTime.now().minusDays(3))
                .arrivalAt(null)
                .build();

        tripDto2 = ExternalTripDto.builder()
                .id(tripId2)
                .tripNo("TRP-2026-0002")
                .vesselId(vesselId)
                .status("ARRIVED")
                .departureAt(OffsetDateTime.now().minusDays(10))
                .arrivalAt(OffsetDateTime.now().minusDays(5))
                .build();
    }

    @Test
    @DisplayName("Successfully retrieves aggregated trip and catch count summary following vessel -> trips -> catches flow")
    void testGetVesselTripCatchSummary_Success() {
        when(vesselRepository.findById(vesselId)).thenReturn(Optional.of(testVessel));
        when(vesselTripClient.getTripsByVesselId(vesselId)).thenReturn(List.of(tripDto1, tripDto2));
        when(catchClient.getCatchRecordCountByTripId(tripId1)).thenReturn(4L);
        when(catchClient.getCatchRecordCountByTripId(tripId2)).thenReturn(7L);
        when(documentClient.getCertificateCountByVesselId(vesselId)).thenReturn(16L);

        VesselTripCatchSummaryResponse response = vesselService.getVesselTripCatchSummary(vesselId, null);

        assertNotNull(response);
        assertEquals(vesselId, response.getVesselId());
        assertEquals("St. Mary II", response.getName());
        assertEquals("IND-TN-15-MM-2478", response.getRegistrationNo());
        assertEquals(2L, response.getTotalTrips());
        // Total catch records is the count sum (4 + 7 = 11)
        assertEquals(11L, response.getTotalCatchRecords());
        assertEquals(16L, response.getTotalCertificates());
        assertEquals(2, response.getTrips().size());

        // Validate individual trip catch counts
        VesselTripSummaryDto summary1 = response.getTrips().get(0);
        assertEquals(tripId1, summary1.getTripId());
        assertEquals(4L, summary1.getCatchRecordCount());

        VesselTripSummaryDto summary2 = response.getTrips().get(1);
        assertEquals(tripId2, summary2.getTripId());
        assertEquals(7L, summary2.getCatchRecordCount());

        verify(vesselRepository).findById(vesselId);
        verify(vesselTripClient).getTripsByVesselId(vesselId);
        verify(catchClient).getCatchRecordCountByTripId(tripId1);
        verify(catchClient).getCatchRecordCountByTripId(tripId2);
        verify(documentClient).getCertificateCountByVesselId(vesselId);
    }

    @Test
    @DisplayName("Throws ResourceNotFoundException when vessel does not exist")
    void testGetVesselTripCatchSummary_VesselNotFound() {
        when(vesselRepository.findById(vesselId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                vesselService.getVesselTripCatchSummary(vesselId, null));

        verify(vesselRepository).findById(vesselId);
        verifyNoInteractions(vesselTripClient, catchClient, documentClient);
    }

    @Test
    @DisplayName("Filters by specific tripId when requested")
    void testGetVesselTripCatchSummary_WithTripIdFilter() {
        when(vesselRepository.findById(vesselId)).thenReturn(Optional.of(testVessel));
        when(vesselTripClient.getTripsByVesselId(vesselId)).thenReturn(List.of(tripDto1, tripDto2));
        when(catchClient.getCatchRecordCountByTripId(tripId2)).thenReturn(7L);
        when(documentClient.getCertificateCountByVesselId(vesselId)).thenReturn(5L);

        VesselTripCatchSummaryResponse response = vesselService.getVesselTripCatchSummary(vesselId, tripId2);

        assertNotNull(response);
        assertEquals(2L, response.getTotalTrips()); // Total trips on vessel is still 2
        assertEquals(7L, response.getTotalCatchRecords()); // Only filtered trip counted
        assertEquals(1, response.getTrips().size());
        assertEquals(tripId2, response.getTrips().get(0).getTripId());
        assertEquals(7L, response.getTrips().get(0).getCatchRecordCount());
    }

    @Test
    @DisplayName("Throws BadRequestException when requested tripId does not belong to vessel")
    void testGetVesselTripCatchSummary_TripNotBelongingToVessel() {
        UUID foreignTripId = UUID.randomUUID();
        when(vesselRepository.findById(vesselId)).thenReturn(Optional.of(testVessel));
        when(vesselTripClient.getTripsByVesselId(vesselId)).thenReturn(List.of(tripDto1, tripDto2));

        assertThrows(BadRequestException.class, () ->
                vesselService.getVesselTripCatchSummary(vesselId, foreignTripId));
    }

    @Test
    @DisplayName("Successfully retrieves single trip catch summary by tripId")
    void testGetTripCatchSummary_Success() {
        when(vesselRepository.existsById(vesselId)).thenReturn(true);
        when(vesselTripClient.getTripById(tripId1)).thenReturn(tripDto1);
        when(catchClient.getCatchRecordCountByTripId(tripId1)).thenReturn(9L);

        VesselTripSummaryDto summary = vesselService.getTripCatchSummary(vesselId, tripId1);

        assertNotNull(summary);
        assertEquals(tripId1, summary.getTripId());
        assertEquals("TRP-2026-0001", summary.getTripNo());
        assertEquals(9L, summary.getCatchRecordCount());
    }
}

