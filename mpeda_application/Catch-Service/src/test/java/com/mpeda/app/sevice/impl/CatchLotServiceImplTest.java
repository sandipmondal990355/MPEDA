package com.mpeda.app.sevice.impl;

import com.mpeda.app.dto.catchlot.CatchLotResponse;
import com.mpeda.app.dto.catchlot.CreateCatchLotRequest;
import com.mpeda.app.dto.catchlot.TripCatchLotsResponse;
import com.mpeda.app.entity.CatchLot;
import com.mpeda.app.enums.LotStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.mapper.CatchLotMapper;
import com.mpeda.app.repository.CatchLotRepository;
import com.mpeda.app.repository.ProcurementRepository;
import com.mpeda.app.sevice.SpeciesLookupService;
import com.mpeda.app.sevice.VesselTripLookupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatchLotServiceImplTest {

        private static final Instant FIXED_INSTANT = Instant.parse("2026-12-07T12:00:00Z");

        @Mock
        private CatchLotRepository catchLotRepository;
        @Mock
        private ProcurementRepository procurementRepository;
        @Mock
        private SpeciesLookupService speciesLookupService;
        @Mock
        private VesselTripLookupService vesselTripLookupService;

        private CatchLotServiceImpl service;

        @BeforeEach
        void setUp() {
                Clock fixedClock = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
                service = new CatchLotServiceImpl(
                                catchLotRepository,
                                procurementRepository,
                                new CatchLotMapper(),
                                speciesLookupService,
                                vesselTripLookupService,
                                fixedClock);
        }

        @Test
        void generateCatchLots_savesOneRowPerSpecies_enrichesVesselTrip_andConfirmsProcurements() {
                UUID vesselId = UUID.randomUUID();
                UUID tripId = UUID.randomUUID();
                UUID species1 = UUID.randomUUID();
                UUID species2 = UUID.randomUUID();
                UUID buyerId = UUID.randomUUID();
                UUID sellerId = UUID.randomUUID();
                OffsetDateTime lotDate = OffsetDateTime.of(2026, 12, 7, 12, 0, 0, 0, ZoneOffset.UTC);

                when(vesselTripLookupService.findVesselsByIds(anyCollection()))
                                .thenReturn(Map.of(vesselId, new VesselTripLookupService.VesselInfo(
                                                Map.of("vesselId", vesselId, "licenseNo", "KL-07-123"),
                                                "R. Menon")));
                when(vesselTripLookupService.findTripsByIds(anyCollection()))
                                .thenReturn(Map.of(tripId, Map.of("tripId", tripId, "tripNo", "TRP-2026-01")));
                when(speciesLookupService.findSpeciesNamesByIds(anyCollection()))
                                .thenReturn(Map.of(species1, "Yellowfin Tuna", species2, "Indian Mackerel"));

                when(catchLotRepository.saveAll(any())).thenAnswer(inv -> {
                        List<CatchLot> list = inv.getArgument(0);
                        for (CatchLot lot : list) {
                                lot.setId(UUID.randomUUID());
                                lot.setCreatedAt(lotDate);
                                lot.setUpdatedAt(lotDate);
                        }
                        return list;
                });

                List<CreateCatchLotRequest> requests = List.of(
                                CreateCatchLotRequest.builder()
                                                .vesselId(vesselId)
                                                .tripId(tripId)
                                                .speciesId(species1)
                                                .quantity(new BigDecimal("824.500"))
                                                .buyerId(buyerId)
                                                .sellerId(sellerId)
                                                .date(lotDate)
                                                .build(),
                                CreateCatchLotRequest.builder()
                                                .vesselId(vesselId)
                                                .tripId(tripId)
                                                .speciesId(species2)
                                                .quantity(new BigDecimal("500.000"))
                                                .buyerId(buyerId)
                                                .sellerId(sellerId)
                                                .date(lotDate)
                                                .build());

                List<CatchLotResponse> result = service.generateCatchLots(requests);

                assertThat(result).hasSize(2);
                assertThat(result.get(0).getSpeciesName()).isEqualTo("Yellowfin Tuna");
                assertThat(result.get(0).getVesselOwner()).isEqualTo("R. Menon");
                assertThat(result.get(0).getVesselData()).containsEntry("licenseNo", "KL-07-123");
                assertThat(result.get(0).getTripData()).containsEntry("tripNo", "TRP-2026-01");
                assertThat(result.get(0).getStatus()).isEqualTo(LotStatus.CREATED);
                assertThat(result.get(1).getSpeciesName()).isEqualTo("Indian Mackerel");

                @SuppressWarnings("unchecked")
                ArgumentCaptor<List<CatchLot>> captor = ArgumentCaptor.forClass(List.class);
                verify(catchLotRepository).saveAll(captor.capture());
                assertThat(captor.getValue()).hasSize(2);

                verify(procurementRepository).confirmReservedByVesselTripAndSpecies(
                                vesselId, tripId, species1, OffsetDateTime.ofInstant(FIXED_INSTANT, ZoneOffset.UTC));
                verify(procurementRepository).confirmReservedByVesselTripAndSpecies(
                                vesselId, tripId, species2, OffsetDateTime.ofInstant(FIXED_INSTANT, ZoneOffset.UTC));
        }

        @Test
        void generateCatchLots_throwsBadRequestWhenEmpty() {
                assertThatThrownBy(() -> service.generateCatchLots(List.of()))
                                .isInstanceOf(BadRequestException.class);
        }

        @Test
        void generateCatchLots_throwsConflictWhenLotNoExists() {
                CreateCatchLotRequest req = CreateCatchLotRequest.builder()
                                .vesselId(UUID.randomUUID())
                                .tripId(UUID.randomUUID())
                                .speciesId(UUID.randomUUID())
                                .quantity(new BigDecimal("100.000"))
                                .buyerId(UUID.randomUUID())
                                .sellerId(UUID.randomUUID())
                                .lotNo("CLOT-DUP-1")
                                .build();

                when(catchLotRepository.existsByLotNo("CLOT-DUP-1")).thenReturn(true);

                assertThatThrownBy(() -> service.generateCatchLots(List.of(req)))
                                .isInstanceOf(ConflictException.class);
        }

        @Test
        void getLotsByTripId_returnsSummaryAndLots() {
                UUID tripId = UUID.randomUUID();
                UUID speciesId = UUID.randomUUID();

                CatchLot lot = new CatchLot();
                lot.setId(UUID.randomUUID());
                lot.setLotNo("CLOT-20261207-12345678");
                lot.setVesselId(UUID.randomUUID());
                lot.setTripId(tripId);
                lot.setSpeciesId(speciesId);
                lot.setQuantity(new BigDecimal("350.250"));
                lot.setUnit("KG");
                lot.setBuyerId(UUID.randomUUID());
                lot.setSellerId(UUID.randomUUID());
                lot.setVesselOwner("R. Menon");
                lot.setLotDate(OffsetDateTime.ofInstant(FIXED_INSTANT, ZoneOffset.UTC));
                lot.setStatus(LotStatus.CREATED);

                when(catchLotRepository.findByTripIdAndOptionalAgentId(tripId, null)).thenReturn(List.of(lot));
                when(speciesLookupService.findSpeciesNamesByIds(anyCollection()))
                                .thenReturn(Map.of(speciesId, "King Fish"));

                TripCatchLotsResponse response = service.getLotsByTripId(tripId, null);

                assertThat(response.getTripId()).isEqualTo(tripId);
                assertThat(response.getAgentId()).isNull();
                assertThat(response.getTotalLots()).isEqualTo(1);
                assertThat(response.getTotalQuantity()).isEqualByComparingTo("350.250");
                assertThat(response.getLots()).hasSize(1);
                assertThat(response.getLots().get(0).getSpeciesName()).isEqualTo("King Fish");
        }

        @Test
        void getLotsByTripId_withAgentId_filtersByAgent() {
                UUID tripId = UUID.randomUUID();
                UUID agentId = UUID.randomUUID();
                when(catchLotRepository.findByTripIdAndOptionalAgentId(tripId, agentId)).thenReturn(List.of());

                TripCatchLotsResponse response = service.getLotsByTripId(tripId, agentId);

                assertThat(response.getTripId()).isEqualTo(tripId);
                assertThat(response.getAgentId()).isEqualTo(agentId);
                assertThat(response.getTotalLots()).isZero();
                verify(catchLotRepository).findByTripIdAndOptionalAgentId(tripId, agentId);
        }
}
