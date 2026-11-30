package com.mpeda.app.sevice.impl;

import com.mpeda.app.dto.TripCatchesResponse;
import com.mpeda.app.entity.CatchLocation;
import com.mpeda.app.entity.CatchRecord;
import com.mpeda.app.enums.CatchStatus;
import com.mpeda.app.mapper.CatchMapper;
import com.mpeda.app.repository.CatchRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatchServiceImplTripTest {

    @Mock
    private CatchRecordRepository catchRepository;

    private CatchServiceImpl catchService;

    @BeforeEach
    void setUp() {
        catchService = new CatchServiceImpl(catchRepository, new CatchMapper());
    }

    @Test
    void getCatchesByTrip_returnsSummaryAndSpeciesDetails() {
        UUID tripId = UUID.randomUUID();
        UUID haulId = UUID.randomUUID();
        UUID species1 = UUID.randomUUID();
        UUID species2 = UUID.randomUUID();

        CatchRecord first = record(tripId, haulId, species1, "12.500", "9.9312000", "76.2673000", CatchStatus.SUBMITTED);
        CatchRecord second = record(tripId, haulId, species2, "7.255", "9.9400000", "76.2700000", CatchStatus.SUBMITTED);

        when(catchRepository.findByTrip(tripId, haulId, CatchStatus.SUBMITTED))
                .thenReturn(List.of(first, second));

        TripCatchesResponse response = catchService.getCatchesByTrip(tripId, haulId, CatchStatus.SUBMITTED);

        assertThat(response.getTripId()).isEqualTo(tripId);
        assertThat(response.getTotalRecords()).isEqualTo(2);
        assertThat(response.getTotalQuantity()).isEqualByComparingTo("19.755");
        assertThat(response.getSpeciesDetails()).hasSize(2);
        assertThat(response.getSpeciesDetails().get(0).getSpeciesId()).isEqualTo(species1);
        assertThat(response.getSpeciesDetails().get(0).getLatitude()).isEqualByComparingTo("9.9312000");
        assertThat(response.getSpeciesDetails().get(1).getSpeciesId()).isEqualTo(species2);
        verify(catchRepository).findByTrip(tripId, haulId, CatchStatus.SUBMITTED);
    }

    @Test
    void getCatchesByTrip_whenEmpty_returnsZeroTotalsAndEmptyList() {
        UUID tripId = UUID.randomUUID();
        when(catchRepository.findByTrip(tripId, null, null)).thenReturn(List.of());

        TripCatchesResponse response = catchService.getCatchesByTrip(tripId, null, null);

        assertThat(response.getTripId()).isEqualTo(tripId);
        assertThat(response.getTotalRecords()).isZero();
        assertThat(response.getTotalQuantity()).isEqualByComparingTo("0.000");
        assertThat(response.getSpeciesDetails()).isEmpty();
    }

    private static CatchRecord record(UUID tripId, UUID haulId, UUID speciesId, String qty,
                                      String lat, String lon, CatchStatus status) {
        CatchRecord record = new CatchRecord();
        record.setId(UUID.randomUUID());
        record.setCatchNo("CAT-20261130-ABC123");
        record.setTripId(tripId);
        record.setHaulId(haulId);
        record.setSpeciesId(speciesId);
        record.setQuantity(new BigDecimal(qty));
        record.setUnit("KG");
        record.setStatus(status);
        record.setCreatedAt(OffsetDateTime.now());

        CatchLocation location = new CatchLocation();
        location.setLatitude(new BigDecimal(lat));
        location.setLongitude(new BigDecimal(lon));
        location.setCapturedAt(OffsetDateTime.now());
        record.addLocation(location);
        return record;
    }
}
