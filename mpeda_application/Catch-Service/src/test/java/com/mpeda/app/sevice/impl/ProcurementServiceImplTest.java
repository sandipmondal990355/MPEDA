package com.mpeda.app.sevice.impl;

import com.mpeda.app.dto.procurement.CreateProcurementRequest;
import com.mpeda.app.dto.procurement.ProcurementResponse;
import com.mpeda.app.dto.procurement.VesselTripProcurementsResponse;
import com.mpeda.app.entity.CatchRecord;
import com.mpeda.app.entity.Procurement;
import com.mpeda.app.enums.CatchStatus;
import com.mpeda.app.enums.ProcurementStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.mapper.ProcurementMapper;
import com.mpeda.app.repository.CatchRecordRepository;
import com.mpeda.app.repository.ProcurementRepository;
import com.mpeda.app.sevice.SpeciesLookupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcurementServiceImplTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-07T12:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);

    @Mock
    private ProcurementRepository procurementRepository;

    @Mock
    private CatchRecordRepository catchRepository;

    @Mock
    private SpeciesLookupService speciesLookupService;

    private ProcurementServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ProcurementServiceImpl(
                procurementRepository,
                catchRepository,
                new ProcurementMapper(),
                speciesLookupService,
                FIXED_CLOCK);
    }

    @Test
    void createProcurement_defaultsToReservedAndLocksFor30Minutes() {
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();

        CatchRecord catchRecord = catchRecord(catchId, tripId, speciesId, "850.000", CatchStatus.SUBMITTED);
        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.of(catchRecord));
        when(procurementRepository.findByCatchIdAndStatus(catchId, ProcurementStatus.RESERVED))
                .thenReturn(List.of());
        when(procurementRepository.sumConfirmedWeightByCatchId(catchId)).thenReturn(BigDecimal.ZERO);
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(speciesId)))
                .thenReturn(Map.of(speciesId, "Indian Oil Sardine"));
        when(procurementRepository.save(any(Procurement.class))).thenAnswer(inv -> {
            Procurement p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        CreateProcurementRequest request = CreateProcurementRequest.builder()
                .buyerId(buyerId)
                .sellerId(sellerId)
                .speciesId(speciesId)
                .vesselId(vesselId)
                .tripId(tripId)
                .catchId(catchId)
                .actualWeight(new BigDecimal("824.500"))
                .remarks("Moisture / ice loss")
                .comment("Verified at harbour")
                .supportingEvidence(List.of("doc-1", "doc-1", " doc-2 "))
                .build();

        ProcurementResponse response = service.createProcurement(request);

        OffsetDateTime expectedNow = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);
        assertThat(response.getStatus()).isEqualTo(ProcurementStatus.RESERVED);
        assertThat(response.isLocked()).isTrue();
        assertThat(response.getLockedAt()).isEqualTo(expectedNow);
        assertThat(response.getLockedUntil()).isEqualTo(expectedNow.plusMinutes(30));
        assertThat(response.getConfirmedAt()).isNull();
        assertThat(response.getEstimatedWeightByCaptain()).isEqualByComparingTo("850.000");
        assertThat(response.getActualWeight()).isEqualByComparingTo("824.500");
        assertThat(response.getVariance()).isEqualByComparingTo("-25.500");
        assertThat(response.getAvailableQuantity()).isEqualByComparingTo("25.500");
        assertThat(response.getSpeciesName()).isEqualTo("Indian Oil Sardine");
        assertThat(response.getSupportingEvidence()).containsExactly("doc-1", "doc-2");

        verify(catchRepository).findByIdForUpdate(catchId);
        verify(procurementRepository).expireReservationsForCatch(catchId, expectedNow);
    }

    @Test
    void createProcurement_confirmedStatus_doesNotSetLock() {
        UUID tripId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();

        CatchRecord catchRecord = catchRecord(catchId, tripId, speciesId, "1000.000", CatchStatus.SUBMITTED);
        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.of(catchRecord));
        when(procurementRepository.findByCatchIdAndStatus(catchId, ProcurementStatus.RESERVED))
                .thenReturn(List.of());
        when(procurementRepository.sumConfirmedWeightByCatchId(catchId)).thenReturn(new BigDecimal("200.000"));
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(speciesId)))
                .thenReturn(Map.of(speciesId, "Yellowfin Tuna"));
        when(procurementRepository.save(any(Procurement.class))).thenAnswer(inv -> {
            Procurement p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        CreateProcurementRequest request = CreateProcurementRequest.builder()
                .buyerId(UUID.randomUUID())
                .sellerId(UUID.randomUUID())
                .speciesId(speciesId)
                .vesselId(UUID.randomUUID())
                .tripId(tripId)
                .catchId(catchId)
                .estimatedWeightByCaptain(new BigDecimal("1000.000"))
                .actualWeight(new BigDecimal("500.000"))
                .status(ProcurementStatus.CONFIRMED)
                .build();

        ProcurementResponse response = service.createProcurement(request);

        OffsetDateTime expectedNow = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);
        assertThat(response.getStatus()).isEqualTo(ProcurementStatus.CONFIRMED);
        assertThat(response.isLocked()).isFalse();
        assertThat(response.getLockedAt()).isNull();
        assertThat(response.getLockedUntil()).isNull();
        assertThat(response.getConfirmedAt()).isEqualTo(expectedNow);
        assertThat(response.getAvailableQuantity()).isEqualByComparingTo("300.000");
        assertThat(response.getVariance()).isEqualByComparingTo("-500.000");
    }

    @Test
    void createProcurement_whenCatchHasActiveReservedLock_throwsConflict() {
        UUID tripId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();

        CatchRecord catchRecord = catchRecord(catchId, tripId, speciesId, "500.000", CatchStatus.SUBMITTED);
        Procurement activeLock = new Procurement();
        activeLock.setId(UUID.randomUUID());
        activeLock.setCatchId(catchId);
        activeLock.setStatus(ProcurementStatus.RESERVED);
        activeLock.setLockedUntil(OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC).plusMinutes(15));

        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.of(catchRecord));
        when(procurementRepository.findByCatchIdAndStatus(catchId, ProcurementStatus.RESERVED))
                .thenReturn(List.of(activeLock));

        CreateProcurementRequest request = CreateProcurementRequest.builder()
                .buyerId(UUID.randomUUID())
                .sellerId(UUID.randomUUID())
                .speciesId(speciesId)
                .vesselId(UUID.randomUUID())
                .tripId(tripId)
                .catchId(catchId)
                .actualWeight(new BigDecimal("200.000"))
                .build();

        assertThatThrownBy(() -> service.createProcurement(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("currently locked");
    }

    @Test
    void createProcurement_validationAndStateGuards() {
        UUID tripId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();

        CreateProcurementRequest cancelledReq = CreateProcurementRequest.builder()
                .buyerId(UUID.randomUUID())
                .sellerId(UUID.randomUUID())
                .speciesId(speciesId)
                .vesselId(UUID.randomUUID())
                .tripId(tripId)
                .catchId(catchId)
                .actualWeight(new BigDecimal("10.000"))
                .status(ProcurementStatus.CANCELLED)
                .build();
        assertThatThrownBy(() -> service.createProcurement(cancelledReq))
                .isInstanceOf(BadRequestException.class);

        CreateProcurementRequest validReq = CreateProcurementRequest.builder()
                .buyerId(UUID.randomUUID())
                .sellerId(UUID.randomUUID())
                .speciesId(speciesId)
                .vesselId(UUID.randomUUID())
                .tripId(tripId)
                .catchId(catchId)
                .actualWeight(new BigDecimal("10.000"))
                .build();

        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createProcurement(validReq))
                .isInstanceOf(ResourceNotFoundException.class);

        CatchRecord wrongTrip = catchRecord(catchId, UUID.randomUUID(), speciesId, "100.000", CatchStatus.SUBMITTED);
        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.of(wrongTrip));
        assertThatThrownBy(() -> service.createProcurement(validReq))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("trip");

        CatchRecord wrongSpecies = catchRecord(catchId, tripId, UUID.randomUUID(), "100.000", CatchStatus.SUBMITTED);
        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.of(wrongSpecies));
        assertThatThrownBy(() -> service.createProcurement(validReq))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("species");

        CatchRecord rejected = catchRecord(catchId, tripId, speciesId, "100.000", CatchStatus.REJECTED);
        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.of(rejected));
        assertThatThrownBy(() -> service.createProcurement(validReq))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("REJECTED");
    }

    @Test
    void createProcurement_whenNoAvailableQuantityRemaining_throwsConflict() {
        UUID tripId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();

        CatchRecord catchRecord = catchRecord(catchId, tripId, speciesId, "500.000", CatchStatus.SUBMITTED);
        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.of(catchRecord));
        when(procurementRepository.findByCatchIdAndStatus(catchId, ProcurementStatus.RESERVED))
                .thenReturn(List.of());
        when(procurementRepository.sumConfirmedWeightByCatchId(catchId)).thenReturn(new BigDecimal("500.000"));

        CreateProcurementRequest request = CreateProcurementRequest.builder()
                .buyerId(UUID.randomUUID())
                .sellerId(UUID.randomUUID())
                .speciesId(speciesId)
                .vesselId(UUID.randomUUID())
                .tripId(tripId)
                .catchId(catchId)
                .actualWeight(new BigDecimal("50.000"))
                .build();

        assertThatThrownBy(() -> service.createProcurement(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("No available quantity");
    }

    @Test
    void getProcurementsByVesselAndTrip_expiresStaleLocksAndAggregatesTotals() {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID species1 = UUID.randomUUID();
        UUID species2 = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);

        Procurement first = procurement(vesselId, tripId, species1, "100.000", "90.000", "-10.000",
                ProcurementStatus.RESERVED, now.plusMinutes(20));
        Procurement second = procurement(vesselId, tripId, species2, "200.000", "210.000", "10.000",
                ProcurementStatus.CONFIRMED, null);

        when(procurementRepository.findByVesselIdAndTripId(vesselId, tripId, null, null))
                .thenReturn(List.of(first, second));
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(species1, species2)))
                .thenReturn(Map.of(species1, "Prawn", species2, "Yellowfin Tuna"));

        VesselTripProcurementsResponse response = service.getProcurementsByVesselAndTrip(
                vesselId, tripId, null, null);

        verify(procurementRepository).expireReservationsForVesselAndTrip(vesselId, tripId, now);
        assertThat(response.getVesselId()).isEqualTo(vesselId);
        assertThat(response.getTripId()).isEqualTo(tripId);
        assertThat(response.getTotalRecords()).isEqualTo(2);
        assertThat(response.getTotalEstimatedWeight()).isEqualByComparingTo("300.000");
        assertThat(response.getTotalActualWeight()).isEqualByComparingTo("300.000");
        assertThat(response.getTotalVariance()).isEqualByComparingTo("0.000");
        assertThat(response.getProcurements()).hasSize(2);
        assertThat(response.getProcurements().get(0).getSpeciesName()).isEqualTo("Prawn");
        assertThat(response.getProcurements().get(0).isLocked()).isTrue();
        assertThat(response.getProcurements().get(1).getSpeciesName()).isEqualTo("Yellowfin Tuna");
        assertThat(response.getProcurements().get(1).isLocked()).isFalse();
    }

    @Test
    void getProcurementByTripVesselAndId_expiresStaleReservedRecordAndThrowsWhenMissing() {
        UUID tripId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID procurementId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);

        Procurement expired = procurement(vesselId, tripId, speciesId, "500.000", "480.000", "-20.000",
                ProcurementStatus.RESERVED, now.minusMinutes(1));
        expired.setId(procurementId);

        when(procurementRepository.findByIdAndTripIdAndVesselId(procurementId, tripId, vesselId))
                .thenReturn(Optional.of(expired));
        when(procurementRepository.save(expired)).thenReturn(expired);
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(speciesId)))
                .thenReturn(Map.of(speciesId, "King Fish"));

        ProcurementResponse response = service.getProcurementByTripVesselAndId(tripId, vesselId, procurementId);

        assertThat(response.getStatus()).isEqualTo(ProcurementStatus.CANCELLED);
        assertThat(response.isLocked()).isFalse();
        assertThat(response.getLockedUntil()).isNull();
        assertThat(response.getSpeciesName()).isEqualTo("King Fish");

        UUID missingId = UUID.randomUUID();
        when(procurementRepository.findByIdAndTripIdAndVesselId(missingId, tripId, vesselId))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getProcurementByTripVesselAndId(tripId, vesselId, missingId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void releaseExpiredLocks_callsRepositoryWithCurrentTime() {
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);
        when(procurementRepository.expireAllStaleReservations(now)).thenReturn(3);

        int count = service.releaseExpiredLocks();

        assertThat(count).isEqualTo(3);
        verify(procurementRepository).expireAllStaleReservations(now);
    }

    private static CatchRecord catchRecord(UUID id, UUID tripId, UUID speciesId, String qty, CatchStatus status) {
        CatchRecord record = new CatchRecord();
        record.setId(id);
        record.setCatchNo("CAT-20261207-ABC123");
        record.setTripId(tripId);
        record.setSpeciesId(speciesId);
        record.setQuantity(new BigDecimal(qty));
        record.setUnit("KG");
        record.setStatus(status);
        return record;
    }

    private static Procurement procurement(UUID vesselId, UUID tripId, UUID speciesId,
                                           String est, String act, String var,
                                           ProcurementStatus status, OffsetDateTime lockedUntil) {
        Procurement p = new Procurement();
        p.setId(UUID.randomUUID());
        p.setBuyerId(UUID.randomUUID());
        p.setSellerId(UUID.randomUUID());
        p.setVesselId(vesselId);
        p.setTripId(tripId);
        p.setCatchId(UUID.randomUUID());
        p.setSpeciesId(speciesId);
        p.setEstimatedWeightByCaptain(new BigDecimal(est));
        p.setActualWeight(new BigDecimal(act));
        p.setVariance(new BigDecimal(var));
        p.setAvailableQuantity(new BigDecimal("0.000"));
        p.setStatus(status);
        p.setLockedUntil(lockedUntil);
        return p;
    }
}
