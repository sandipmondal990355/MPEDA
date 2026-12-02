package com.mpeda.app.service.impl;

import com.mpeda.app.client.MasterDataClient;
import com.mpeda.app.dto.TodayCountResponse;
import com.mpeda.app.enums.TripStatus;
import com.mpeda.app.repository.TripRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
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
}
