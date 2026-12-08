package com.mpeda.app.sevice.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.dto.procurement.CancelProcurementRequest;
import com.mpeda.app.dto.procurement.CancelProcurementResponse;
import com.mpeda.app.dto.procurement.CreateProcurementRequest;
import com.mpeda.app.dto.procurement.ProcurementCancellationResponse;
import com.mpeda.app.dto.procurement.ProcurementResponse;
import com.mpeda.app.dto.procurement.VesselTripProcurementsResponse;
import com.mpeda.app.entity.CatchRecord;
import com.mpeda.app.entity.Procurement;
import com.mpeda.app.entity.ProcurementCancellation;
import com.mpeda.app.enums.CatchStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.mapper.ProcurementMapper;
import com.mpeda.app.repository.CatchRecordRepository;
import com.mpeda.app.repository.ProcurementCancellationRepository;
import com.mpeda.app.repository.ProcurementRepository;
import com.mpeda.app.sevice.SpeciesLookupService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcurementServiceImplTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-07T12:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Mock
    private ProcurementRepository procurementRepository;

    @Mock
    private ProcurementCancellationRepository procurementCancellationRepository;

    @Mock
    private CatchRecordRepository catchRepository;

    @Mock
    private SpeciesLookupService speciesLookupService;

    private ProcurementServiceImpl service;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        service = new ProcurementServiceImpl(
                procurementRepository,
                procurementCancellationRepository,
                catchRepository,
                new ProcurementMapper(),
                speciesLookupService,
                FIXED_CLOCK);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createProcurement_withAgentJwtRole_setsAgentReservedAndLocksFor30Minutes() {
        setJwtRole("AGENT");

        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();

        CatchRecord catchRecord = catchRecord(catchId, tripId, speciesId, "850.000", CatchStatus.SUBMITTED);
        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.of(catchRecord));
        when(procurementRepository.findExpiredReservationsForCatch(catchId, OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC)))
                .thenReturn(List.of());
        when(procurementRepository.findReservedByCatchId(catchId)).thenReturn(List.of());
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
                .build();

        ProcurementResponse response = service.createProcurement(request);

        OffsetDateTime expectedNow = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);
        assertThat(response.getStatus()).isEqualTo("AGENT_RESERVED");
        assertThat(response.isLocked()).isTrue();
        assertThat(response.getLockedAt()).isEqualTo(expectedNow);
        assertThat(response.getLockedUntil()).isEqualTo(expectedNow.plusMinutes(30));
        assertThat(response.getConfirmedAt()).isNull();
        assertThat(response.getEstimatedWeightByCaptain()).isEqualByComparingTo("850.000");
        assertThat(response.getActualWeight()).isEqualByComparingTo("824.500");
        assertThat(response.getVariance()).isEqualByComparingTo("-25.500");
        assertThat(response.getAvailableQuantity()).isEqualByComparingTo("25.500");
        assertThat(response.getSpeciesName()).isEqualTo("Indian Oil Sardine");

        verify(catchRepository).findByIdForUpdate(catchId);
        verify(procurementRepository).findExpiredReservationsForCatch(catchId, expectedNow);
    }

    @Test
    void createProcurement_withExporterJwtRole_setsExporterReserved() {
        setJwtRole("EXPORTER");

        UUID tripId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();

        CatchRecord catchRecord = catchRecord(catchId, tripId, speciesId, "1000.000", CatchStatus.SUBMITTED);
        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.of(catchRecord));
        when(procurementRepository.findExpiredReservationsForCatch(any(), any())).thenReturn(List.of());
        when(procurementRepository.findReservedByCatchId(catchId)).thenReturn(List.of());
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
                .actualWeight(new BigDecimal("300.000"))
                .status("RESERVED")
                .build();

        ProcurementResponse response = service.createProcurement(request);

        assertThat(response.getStatus()).isEqualTo("EXPORTER_RESERVED");
        assertThat(response.isLocked()).isTrue();
        assertThat(response.getAvailableQuantity()).isEqualByComparingTo("500.000");
    }

    @Test
    void createProcurement_confirmedStatus_doesNotSetLock() {
        setJwtRole("AGENT");

        UUID tripId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();

        CatchRecord catchRecord = catchRecord(catchId, tripId, speciesId, "1000.000", CatchStatus.SUBMITTED);
        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.of(catchRecord));
        when(procurementRepository.findExpiredReservationsForCatch(any(), any())).thenReturn(List.of());
        when(procurementRepository.findReservedByCatchId(catchId)).thenReturn(List.of());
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
                .status("CONFIRMED")
                .build();

        ProcurementResponse response = service.createProcurement(request);

        OffsetDateTime expectedNow = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);
        assertThat(response.getStatus()).isEqualTo("CONFIRMED");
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
        activeLock.setStatus("AGENT_RESERVED");
        activeLock.setLockedUntil(OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC).plusMinutes(15));

        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.of(catchRecord));
        when(procurementRepository.findExpiredReservationsForCatch(any(), any())).thenReturn(List.of());
        when(procurementRepository.findReservedByCatchId(catchId)).thenReturn(List.of(activeLock));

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
                .status("CANCELLED")
                .build();
        assertThatThrownBy(() -> service.createProcurement(cancelledReq))
                .isInstanceOf(BadRequestException.class);

        CreateProcurementRequest invalidReq = CreateProcurementRequest.builder()
                .buyerId(UUID.randomUUID())
                .sellerId(UUID.randomUUID())
                .speciesId(speciesId)
                .vesselId(UUID.randomUUID())
                .tripId(tripId)
                .catchId(catchId)
                .actualWeight(new BigDecimal("10.000"))
                .status("UNKNOWN_STATUS")
                .build();
        assertThatThrownBy(() -> service.createProcurement(invalidReq))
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
        when(procurementRepository.findExpiredReservationsForCatch(any(), any())).thenReturn(List.of());
        when(procurementRepository.findReservedByCatchId(catchId)).thenReturn(List.of());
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
                "80.000", "AGENT_RESERVED", now.plusMinutes(20));
        Procurement second = procurement(vesselId, tripId, species2, "200.000", "210.000", "10.000",
                "0.000", "CONFIRMED", null);

        when(procurementRepository.findExpiredReservationsForVesselAndTrip(vesselId, tripId, now))
                .thenReturn(List.of());
        when(procurementRepository.findByVesselIdAndTripId(vesselId, tripId, null, null))
                .thenReturn(List.of(first, second));
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(species1, species2)))
                .thenReturn(Map.of(species1, "Prawn", species2, "Yellowfin Tuna"));

        VesselTripProcurementsResponse response = service.getProcurementsByVesselAndTrip(
                vesselId, tripId, null, null);

        verify(procurementRepository).findExpiredReservationsForVesselAndTrip(vesselId, tripId, now);
        assertThat(response.getVesselId()).isEqualTo(vesselId);
        assertThat(response.getTripId()).isEqualTo(tripId);
        assertThat(response.getTotalRecords()).isEqualTo(2);
        assertThat(response.getTotalEstimatedWeight()).isEqualByComparingTo("300.000");
        assertThat(response.getTotalActualWeight()).isEqualByComparingTo("300.000");
        assertThat(response.getTotalVariance()).isEqualByComparingTo("0.000");
        assertThat(response.getProcurements()).hasSize(2);
        assertThat(response.getProcurements().get(0).getSpeciesName()).isEqualTo("Prawn");
        assertThat(response.getProcurements().get(0).getStatus()).isEqualTo("AGENT_RESERVED");
        assertThat(response.getProcurements().get(0).isLocked()).isTrue();
        assertThat(response.getProcurements().get(1).getSpeciesName()).isEqualTo("Yellowfin Tuna");
        assertThat(response.getProcurements().get(1).isLocked()).isFalse();
    }

    @Test
    void getProcurementByTripVesselAndId_expiresStaleReservedRecordArchivesCancellationAndRollsBack() {
        UUID tripId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID procurementId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);

        Procurement expired = procurement(vesselId, tripId, speciesId, "1000.000", "300.000", "-700.000",
                "500.000", "AGENT_RESERVED", now.minusMinutes(1));
        expired.setId(procurementId);

        Procurement previousConfirmed = procurement(vesselId, tripId, speciesId, "1000.000", "200.000", "-800.000",
                "800.000", "CONFIRMED", null);
        previousConfirmed.setCatchId(expired.getCatchId());

        when(procurementRepository.findByIdAndTripIdAndVesselId(procurementId, tripId, vesselId))
                .thenReturn(Optional.of(expired));
        when(procurementCancellationRepository.existsByProcurementId(procurementId)).thenReturn(false);
        when(procurementRepository.findFirstByCatchIdAndStatusOrderByConfirmedAtDescCreatedAtDesc(
                expired.getCatchId(), "CONFIRMED")).thenReturn(Optional.of(previousConfirmed));
        when(procurementRepository.sumConfirmedWeightByCatchId(expired.getCatchId()))
                .thenReturn(new BigDecimal("200.000"));
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(speciesId)))
                .thenReturn(Map.of(speciesId, "King Fish"));

        ProcurementResponse response = service.getProcurementByTripVesselAndId(tripId, vesselId, procurementId);

        assertThat(response.getStatus()).isEqualTo("CANCELLED");
        assertThat(response.isLocked()).isFalse();
        assertThat(response.getLockedUntil()).isNull();
        assertThat(response.getEstimatedWeightByCaptain()).isEqualByComparingTo("1000.000");
        assertThat(response.getActualWeight()).isEqualByComparingTo("200.000");
        assertThat(response.getAvailableQuantity()).isEqualByComparingTo("800.000");
        assertThat(response.getSpeciesName()).isEqualTo("King Fish");

        verify(procurementCancellationRepository).saveAll(any());
        verify(procurementRepository).deleteAllInBatch(List.of(expired));
        verify(procurementRepository).flush();

        UUID missingId = UUID.randomUUID();
        when(procurementRepository.findByIdAndTripIdAndVesselId(missingId, tripId, vesselId))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getProcurementByTripVesselAndId(tripId, vesselId, missingId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void cancelProcurement_deletesFromProcurementArchivesCancellationAndRollsBackToPrevious() {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();
        UUID reservedId = UUID.randomUUID();
        UUID previousId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);

        Procurement reserved = procurement(vesselId, tripId, speciesId, "1000.000", "300.000", "-700.000",
                "500.000", "AGENT_RESERVED", now.plusMinutes(20));
        reserved.setId(reservedId);
        reserved.setCatchId(catchId);

        Procurement previousConfirmed = procurement(vesselId, tripId, speciesId, "1000.000", "200.000", "-800.000",
                "800.000", "CONFIRMED", null);
        previousConfirmed.setId(previousId);
        previousConfirmed.setCatchId(catchId);

        when(procurementRepository.findById(reservedId)).thenReturn(Optional.of(reserved));
        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.empty());
        when(procurementCancellationRepository.existsByProcurementId(reservedId)).thenReturn(false);
        when(procurementRepository.findFirstByCatchIdAndStatusOrderByConfirmedAtDescCreatedAtDesc(catchId, "CONFIRMED"))
                .thenReturn(Optional.of(previousConfirmed));
        when(procurementRepository.sumConfirmedWeightByCatchId(catchId)).thenReturn(new BigDecimal("200.000"));

        CancelProcurementResponse response = service.cancelProcurement(
                reservedId,
                CancelProcurementRequest.builder().cancelledReason("Agent changed mind").build());

        assertThat(response.getProcurementId()).isEqualTo(reservedId);
        assertThat(response.getStatus()).isEqualTo("CANCELLED");
        assertThat(response.getCancelledReason()).isEqualTo("Agent changed mind");
        assertThat(response.getCancelledAt()).isEqualTo(now);
        assertThat(response.getPreviousProcurementId()).isEqualTo(previousId);
        assertThat(response.getEstimatedWeightByCaptain()).isEqualByComparingTo("1000.000");
        assertThat(response.getActualWeight()).isEqualByComparingTo("200.000");
        assertThat(response.getVariance()).isEqualByComparingTo("-800.000");
        assertThat(response.getAvailableQuantity()).isEqualByComparingTo("800.000");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ProcurementCancellation>> captor = ArgumentCaptor.forClass(List.class);
        verify(procurementCancellationRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(1);
        assertThat(captor.getValue().get(0).getProcurementId()).isEqualTo(reservedId);
        assertThat(captor.getValue().get(0).getStatus()).isEqualTo("CANCELLED");
        assertThat(captor.getValue().get(0).getCancelledReason()).isEqualTo("Agent changed mind");

        verify(procurementRepository).deleteAllInBatch(List.of(reserved));
        verify(procurementRepository).flush();
    }

    @Test
    void cancelProcurement_whenNoPreviousConfirmedExists_resetsToZeroAndFullEstimatedQuantity() {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();
        UUID reservedId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);

        Procurement reserved = procurement(vesselId, tripId, speciesId, "1000.000", "200.000", "-800.000",
                "800.000", "AGENT_RESERVED", now.plusMinutes(20));
        reserved.setId(reservedId);
        reserved.setCatchId(catchId);

        when(procurementRepository.findById(reservedId)).thenReturn(Optional.of(reserved));
        when(procurementCancellationRepository.existsByProcurementId(reservedId)).thenReturn(false);
        when(procurementRepository.findFirstByCatchIdAndStatusOrderByConfirmedAtDescCreatedAtDesc(catchId, "CONFIRMED"))
                .thenReturn(Optional.empty());
        when(procurementRepository.sumConfirmedWeightByCatchId(catchId)).thenReturn(BigDecimal.ZERO);

        CancelProcurementResponse response = service.cancelProcurement(
                reservedId,
                CancelProcurementRequest.builder().cancelledReason("Cancelled first reserve").build());

        assertThat(response.getPreviousProcurementId()).isNull();
        assertThat(response.getEstimatedWeightByCaptain()).isEqualByComparingTo("1000.000");
        assertThat(response.getActualWeight()).isEqualByComparingTo("0.000");
        assertThat(response.getVariance()).isEqualByComparingTo("0.000");
        assertThat(response.getAvailableQuantity()).isEqualByComparingTo("1000.000");
    }

    @Test
    void cancelProcurement_guardsConfirmedAlreadyCancelledAndMissing() {
        UUID confirmedId = UUID.randomUUID();
        Procurement confirmed = new Procurement();
        confirmed.setId(confirmedId);
        confirmed.setStatus("CONFIRMED");
        when(procurementRepository.findById(confirmedId)).thenReturn(Optional.of(confirmed));

        assertThatThrownBy(() -> service.cancelProcurement(confirmedId,
                CancelProcurementRequest.builder().cancelledReason("reason").build()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("CONFIRMED");

        UUID alreadyCancelledId = UUID.randomUUID();
        when(procurementRepository.findById(alreadyCancelledId)).thenReturn(Optional.empty());
        when(procurementCancellationRepository.existsByProcurementId(alreadyCancelledId)).thenReturn(true);

        assertThatThrownBy(() -> service.cancelProcurement(alreadyCancelledId,
                CancelProcurementRequest.builder().cancelledReason("reason").build()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already cancelled");

        UUID missingId = UUID.randomUUID();
        when(procurementRepository.findById(missingId)).thenReturn(Optional.empty());
        when(procurementCancellationRepository.existsByProcurementId(missingId)).thenReturn(false);

        assertThatThrownBy(() -> service.cancelProcurement(missingId,
                CancelProcurementRequest.builder().cancelledReason("reason").build()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void releaseExpiredLocks_archivesExpiredReservationsAndDeletesFromProcurement() {
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);
        Procurement expired = procurement(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "1000.000", "300.000", "-700.000", "500.000", "AGENT_RESERVED", now.minusMinutes(5));

        when(procurementRepository.findAllExpiredReservations(now)).thenReturn(List.of(expired));
        when(procurementCancellationRepository.existsByProcurementId(expired.getId())).thenReturn(false);

        int count = service.releaseExpiredLocks();

        assertThat(count).isEqualTo(1);
        verify(procurementCancellationRepository).saveAll(any());
        verify(procurementRepository).deleteAllInBatch(List.of(expired));
        verify(procurementRepository).flush();
    }

    @Test
    void releaseExpiredLocks_whenNoneExpired_doesNotDeleteOrSave() {
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);
        when(procurementRepository.findAllExpiredReservations(now)).thenReturn(List.of());

        int count = service.releaseExpiredLocks();

        assertThat(count).isZero();
        verify(procurementCancellationRepository, never()).saveAll(any());
        verify(procurementRepository, never()).deleteAllInBatch(any());
    }

    @Test
    void getCancellations_filtersByProcurementIdOrReturnsAll() {
        UUID procurementId = UUID.randomUUID();
        ProcurementCancellation record = new ProcurementCancellation();
        record.setId(UUID.randomUUID());
        record.setProcurementId(procurementId);
        record.setStatus("CANCELLED");
        record.setCancelledReason(ProcurementServiceImpl.EXPIRED_LOCK_REASON);
        record.setCancelledAt(OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC));

        when(procurementCancellationRepository.findByProcurementId(procurementId)).thenReturn(Optional.of(record));
        List<ProcurementCancellationResponse> filtered = service.getCancellations(procurementId);
        assertThat(filtered).hasSize(1);
        assertThat(filtered.get(0).getProcurementId()).isEqualTo(procurementId);

        when(procurementCancellationRepository.findAllByOrderByCancelledAtDesc()).thenReturn(List.of(record));
        List<ProcurementCancellationResponse> all = service.getCancellations(null);
        assertThat(all).hasSize(1);
    }

    private static void setJwtRole(String role) {
        JsonNode claims = OBJECT_MAPPER.createObjectNode().put("role", role);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "user-1", null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        auth.setDetails(Map.of("claims", claims));
        SecurityContextHolder.getContext().setAuthentication(auth);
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
                                           String est, String act, String var, String avail,
                                           String status, OffsetDateTime lockedUntil) {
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
        p.setAvailableQuantity(new BigDecimal(avail));
        p.setStatus(status);
        p.setLockedUntil(lockedUntil);
        return p;
    }
}
