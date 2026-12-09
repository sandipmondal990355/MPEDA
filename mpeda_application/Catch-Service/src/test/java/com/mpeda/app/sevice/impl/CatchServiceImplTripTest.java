package com.mpeda.app.sevice.impl;

import com.mpeda.app.dto.TripCatchesResponse;
import com.mpeda.app.entity.CatchLocation;
import com.mpeda.app.entity.CatchRecord;
import com.mpeda.app.entity.Procurement;
import com.mpeda.app.enums.CatchStatus;
import com.mpeda.app.mapper.CatchMapper;
import com.mpeda.app.repository.CatchRecordRepository;
import com.mpeda.app.repository.ProcurementRepository;
import com.mpeda.app.sevice.SpeciesLookupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatchServiceImplTripTest {

    @Mock
    private CatchRecordRepository catchRepository;

    @Mock
    private SpeciesLookupService speciesLookupService;

    private CatchServiceImpl catchService;

    @BeforeEach
    void setUp() {
        catchService = new CatchServiceImpl(catchRepository, new CatchMapper(), speciesLookupService);
    }

    @Test
    void getCatchesByTrip_returnsSummaryAndSpeciesDetails() {
        UUID tripId = UUID.randomUUID();
        UUID haulId = UUID.randomUUID();
        UUID species1 = UUID.randomUUID();
        UUID species2 = UUID.randomUUID();

        CatchRecord first = record(tripId, haulId, species1, "12.500", "9.9312000", "76.2673000", CatchStatus.SUBMITTED);
        CatchRecord second = record(tripId, haulId, species2, "7.255", "9.9400000", "76.2700000", CatchStatus.SUBMITTED);
        CatchRecord thirdSameSpecies = record(tripId, UUID.randomUUID(), species1, "3.000", "9.9500000", "76.2800000", CatchStatus.SUBMITTED);

        when(catchRepository.findByTrip(tripId, haulId, CatchStatus.SUBMITTED))
                .thenReturn(List.of(first, second, thirdSameSpecies));
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(species1, species2)))
                .thenReturn(Map.of(species1, "Yellowfin Tuna"));

        TripCatchesResponse response = catchService.getCatchesByTrip(tripId, haulId, CatchStatus.SUBMITTED);

        assertThat(response.getTripId()).isEqualTo(tripId);
        assertThat(response.getTotalRecords()).isEqualTo(3);
        assertThat(response.getTotalQuantity()).isEqualByComparingTo("22.755");
        assertThat(response.getSpeciesDetails()).hasSize(3);
        assertThat(response.getSpeciesDetails().get(0).getSpeciesId()).isEqualTo(species1);
        assertThat(response.getSpeciesDetails().get(0).getSpeciesName()).isEqualTo("Yellowfin Tuna");
        assertThat(response.getSpeciesDetails().get(0).getLatitude()).isEqualByComparingTo("9.9312000");
        assertThat(response.getSpeciesDetails().get(1).getSpeciesId()).isEqualTo(species2);
        assertThat(response.getSpeciesDetails().get(1).getSpeciesName()).isNull();
        assertThat(response.getSpeciesDetails().get(2).getSpeciesName()).isEqualTo("Yellowfin Tuna");
        verify(catchRepository).findByTrip(tripId, haulId, CatchStatus.SUBMITTED);
        verify(speciesLookupService).findSpeciesNamesByIds(Set.of(species1, species2));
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

    @Test
    void getCatchesByTrip_populatesAvailableQuantityFromLatestProcurementOrDefaultsToCatchQuantity() {
        UUID tripId = UUID.randomUUID();
        UUID haulId = UUID.randomUUID();
        UUID species1 = UUID.randomUUID();
        UUID species2 = UUID.randomUUID();

        CatchRecord procuredCatch = record(tripId, haulId, species1, "250.500", "9.9312000", "76.2673000", CatchStatus.SUBMITTED);
        CatchRecord unprocuredCatch = record(tripId, haulId, species2, "100.000", "9.9400000", "76.2700000", CatchStatus.SUBMITTED);

        Procurement latest = new Procurement();
        latest.setCatchId(procuredCatch.getId());
        latest.setTripId(tripId);
        latest.setSpeciesId(species1);
        latest.setAvailableQuantity(new BigDecimal("75.500"));
        latest.setStatus("AGENT_RESERVED");

        Procurement older = new Procurement();
        older.setCatchId(procuredCatch.getId());
        older.setTripId(tripId);
        older.setSpeciesId(species1);
        older.setAvailableQuantity(new BigDecimal("150.500"));
        older.setStatus("AGENT_CONFIRMED");

        ProcurementRepository procurementRepository = mock(ProcurementRepository.class);
        CatchServiceImpl serviceWithProc = new CatchServiceImpl(
                catchRepository, new CatchMapper(), speciesLookupService, procurementRepository);

        when(catchRepository.findByTrip(tripId, null, null))
                .thenReturn(List.of(procuredCatch, unprocuredCatch));
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(species1, species2)))
                .thenReturn(Map.of(species1, "Yellowfin Tuna", species2, "Indian mackerel"));
        when(procurementRepository.findActiveByTripIdAndCatchIds(eq(tripId), any()))
                .thenReturn(List.of(latest, older));

        TripCatchesResponse response = serviceWithProc.getCatchesByTrip(tripId, null, null);

        assertThat(response.getSpeciesDetails()).hasSize(2);
        assertThat(response.getSpeciesDetails().get(0).getAvailableQuantity()).isEqualByComparingTo("75.500");
        assertThat(response.getSpeciesDetails().get(1).getAvailableQuantity()).isEqualByComparingTo("100.000");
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
