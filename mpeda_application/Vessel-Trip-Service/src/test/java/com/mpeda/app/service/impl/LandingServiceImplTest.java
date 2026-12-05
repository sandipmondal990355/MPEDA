package com.mpeda.app.service.impl;

import com.mpeda.app.client.MasterDataClient;
import com.mpeda.app.dto.HomePortLandingResponse;
import com.mpeda.app.dto.LandingTripDto;
import com.mpeda.app.dto.TodayCountResponse;
import com.mpeda.app.dto.client.HarbourDto;
import com.mpeda.app.dto.client.VesselDto;
import com.mpeda.app.entity.Trip;
import com.mpeda.app.enums.ArrivalScheduleStatus;
import com.mpeda.app.enums.TripStatus;
import com.mpeda.app.repository.TripRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LandingServiceImplTest {

    @Mock
    private TripRepository tripRepository;

    @Mock
    private MasterDataClient masterDataClient;

    @Test
    void getTodayCountsQueriesArrivedTripsForBusinessDayAndPreservesOtherCounts() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-02T06:45:00Z"), ZoneOffset.UTC);
        LandingServiceImpl service = new LandingServiceImpl(tripRepository, masterDataClient, "Asia/Kolkata", clock);

        OffsetDateTime expectedFrom = OffsetDateTime.parse("2026-12-02T00:00:00+05:30");
        OffsetDateTime expectedTo = OffsetDateTime.parse("2026-12-03T00:00:00+05:30");
        when(tripRepository.countByStatusAndArrivalAtBetween(TripStatus.ARRIVED, expectedFrom, expectedTo))
                .thenReturn(1L);

        TodayCountResponse response = service.getTodayCounts();

        assertThat(response.getDate()).isEqualTo(LocalDate.of(2026, 12, 2));
        assertThat(response.getTodaysLandings()).isEqualTo(1L);
        assertThat(response.getPendingWeighing()).isEqualTo(8L);
        assertThat(response.getCompleted()).isEqualTo(16L);
        assertThat(response.getPendingPurchase()).isEqualTo(5L);
        verify(tripRepository).countByStatusAndArrivalAtBetween(TripStatus.ARRIVED, expectedFrom, expectedTo);
    }

    @Test
    void getTodayCountsUsesConfiguredTimezoneAcrossUtcMidnight() {
        // 2026-12-02T20:00:00Z is already 2026-12-03T01:30:00+05:30 in Asia/Kolkata
        Clock clock = Clock.fixed(Instant.parse("2026-12-02T20:00:00Z"), ZoneOffset.UTC);
        LandingServiceImpl service = new LandingServiceImpl(tripRepository, masterDataClient, "Asia/Kolkata", clock);

        OffsetDateTime expectedFrom = OffsetDateTime.parse("2026-12-03T00:00:00+05:30");
        OffsetDateTime expectedTo = OffsetDateTime.parse("2026-12-04T00:00:00+05:30");
        when(tripRepository.countByStatusAndArrivalAtBetween(TripStatus.ARRIVED, expectedFrom, expectedTo))
                .thenReturn(3L);

        TodayCountResponse response = service.getTodayCounts();

        assertThat(response.getDate()).isEqualTo(LocalDate.of(2026, 12, 3));
        assertThat(response.getTodaysLandings()).isEqualTo(3L);
        verify(tripRepository).countByStatusAndArrivalAtBetween(TripStatus.ARRIVED, expectedFrom, expectedTo);
    }

    @Test
    void getTodaysLandingsComputesArrivalTimeAndScheduleStatusesAndSortsEarliestFirst() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-05T08:00:00Z"), ZoneOffset.UTC);
        LandingServiceImpl service = new LandingServiceImpl(tripRepository, masterDataClient, "Asia/Kolkata", clock);

        UUID portId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        HarbourDto harbour = new HarbourDto();
        harbour.setId(portId);
        harbour.setName("Paradip Fishing Harbour");
        harbour.setCode("PARADIP-01");
        when(masterDataClient.findHarbourByName("Paradip Fishing Harbour")).thenReturn(harbour);

        VesselDto vessel = new VesselDto();
        vessel.setId(vesselId);
        vessel.setName("FV Sagar Jyoti");
        when(masterDataClient.getVesselById(vesselId)).thenReturn(vessel);

        // 09:00Z = 14:30 IST (ON_TIME: arrived 5 mins early)
        Trip onTimeTrip = new Trip();
        onTimeTrip.setId(UUID.randomUUID());
        onTimeTrip.setTripNo("TRP-1");
        onTimeTrip.setVesselId(vesselId);
        onTimeTrip.setStatus(TripStatus.ARRIVED);
        onTimeTrip.setArrivalAt(OffsetDateTime.parse("2026-12-05T09:00:00Z"));
        onTimeTrip.setExpectedReturnAt(OffsetDateTime.parse("2026-12-05T09:05:00Z"));

        // 10:40Z = 16:10 IST (DELAYED: arrived 1 min after expected)
        Trip delayedTrip = new Trip();
        delayedTrip.setId(UUID.randomUUID());
        delayedTrip.setTripNo("TRP-2");
        delayedTrip.setVesselId(vesselId);
        delayedTrip.setStatus(TripStatus.CLOSED);
        delayedTrip.setArrivalAt(OffsetDateTime.parse("2026-12-05T10:40:00Z"));
        delayedTrip.setExpectedReturnAt(OffsetDateTime.parse("2026-12-05T10:39:00Z"));

        // 13:15Z = 18:45 IST (SCHEDULED: ACTIVE, arrivalAt is null)
        Trip scheduledTrip = new Trip();
        scheduledTrip.setId(UUID.randomUUID());
        scheduledTrip.setTripNo("TRP-3");
        scheduledTrip.setVesselId(vesselId);
        scheduledTrip.setStatus(TripStatus.ACTIVE);
        scheduledTrip.setExpectedReturnAt(OffsetDateTime.parse("2026-12-05T13:15:00Z"));

        OffsetDateTime expectedFrom = OffsetDateTime.parse("2026-12-05T00:00:00+05:30");
        OffsetDateTime expectedTo = OffsetDateTime.parse("2026-12-06T00:00:00+05:30");
        when(tripRepository.findLandingsOrderByTimeAsc(
                eq(portId), eq(expectedFrom), eq(expectedTo),
                eq(List.of(TripStatus.ARRIVED, TripStatus.CLOSED)),
                eq(TripStatus.ACTIVE),
                any()))
                .thenReturn(new PageImpl<>(List.of(onTimeTrip, delayedTrip, scheduledTrip)));

        HomePortLandingResponse response = service.getTodaysLandings(
                null, "Paradip Fishing Harbour", PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "arrivalAt")));

        List<LandingTripDto> content = response.getLandings().getContent();
        assertThat(content).hasSize(3);
        assertThat(content.get(0).getArrivalTime()).isEqualTo("14:30");
        assertThat(content.get(0).getArrivalStatus()).isEqualTo(ArrivalScheduleStatus.ON_TIME);
        assertThat(content.get(1).getArrivalTime()).isEqualTo("16:10");
        assertThat(content.get(1).getArrivalStatus()).isEqualTo(ArrivalScheduleStatus.DELAYED);
        assertThat(content.get(2).getArrivalTime()).isEqualTo("18:45");
        assertThat(content.get(2).getArrivalStatus()).isEqualTo(ArrivalScheduleStatus.SCHEDULED);
    }

    @Test
    void getTodaysLandingsRoutesDescendingSortToDescQuery() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-05T08:00:00Z"), ZoneOffset.UTC);
        LandingServiceImpl service = new LandingServiceImpl(tripRepository, masterDataClient, "Asia/Kolkata", clock);

        UUID portId = UUID.randomUUID();
        HarbourDto harbour = new HarbourDto();
        harbour.setId(portId);
        when(masterDataClient.getHarbourById(portId)).thenReturn(harbour);

        when(tripRepository.findLandingsOrderByTimeDesc(any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of()));

        service.getTodaysLandings(portId, null, PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "arrivalAt")));

        verify(tripRepository).findLandingsOrderByTimeDesc(any(), any(), any(), any(), any(), any());
    }
}
