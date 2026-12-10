package com.mpeda.app.sevice.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.dto.procurement.CancelProcurementRequest;
import com.mpeda.app.dto.procurement.CancelProcurementResponse;
import com.mpeda.app.dto.procurement.CreateProcurementRequest;
import com.mpeda.app.dto.procurement.LotDetailsResponse;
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
import com.mpeda.app.sevice.ProcurementEmailService;
import com.mpeda.app.sevice.ProcurementLookupService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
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
    void createProcurement_withAgentJwtRole_setsAgentReservedLocksAndNormalizesReasons() {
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
                .reasons(List.of("Moisture / ice loss", "Moisture / ice loss", " Sorting trim "))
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
        assertThat(response.getReasons()).containsExactly("Moisture / ice loss", "Sorting trim");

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
    void createProcurement_confirmedStatusWithAgentRole_setsAgentConfirmedAndRemovesLock() {
        UUID approverId = UUID.randomUUID();
        UUID captainId = UUID.randomUUID();
        setJwtRoleAndUserId("AGENT", approverId);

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
                .captainId(captainId)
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
        assertThat(response.getStatus()).isEqualTo("AGENT_CONFIRMED");
        assertThat(response.isLocked()).isFalse();
        assertThat(response.getLockedAt()).isNull();
        assertThat(response.getLockedUntil()).isNull();
        assertThat(response.getConfirmedAt()).isEqualTo(expectedNow);
        assertThat(response.getCaptainId()).isEqualTo(captainId);
        assertThat(response.getApprovedBy()).isEqualTo(approverId);
        assertThat(response.getAvailableQuantity()).isEqualByComparingTo("300.000");
        assertThat(response.getVariance()).isEqualByComparingTo("-500.000");
    }

    @Test
    void confirmProcurements_confirmsMultipleReservedRecordsAndRemovesLocks() {
        UUID approverId = UUID.randomUUID();
        setJwtRoleAndUserId("CAPTAIN", approverId);

        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID captainId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);

        // No captainId -> AGENT_CONFIRMED regardless of JWT role
        Procurement p1 = procurement(UUID.randomUUID(), UUID.randomUUID(), speciesId,
                "1000.000", "400.000", "-600.000", "600.000", "AGENT_RESERVED", now.plusMinutes(20));
        p1.setId(id1);
        p1.setLockedAt(now.minusMinutes(10));

        // Both sellerId and captainId present -> VESSEL_OPERATOR_CONFIRMED regardless of JWT role (CAPTAIN / VESSEL_OWNER / VESSEL_OPERATOR)
        Procurement p2 = procurement(UUID.randomUUID(), UUID.randomUUID(), speciesId,
                "1000.000", "300.000", "-700.000", "300.000", "VESSEL_OPERATOR_PENDING_APPROVAL", null);
        p2.setId(id2);
        p2.setCaptainId(captainId);

        when(procurementRepository.findAllById(Set.of(id1, id2))).thenReturn(List.of(p1, p2));
        when(procurementRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(speciesId)))
                .thenReturn(Map.of(speciesId, "Yellowfin Tuna"));

        List<ProcurementResponse> responses = service.confirmProcurements(List.of(id1, id2, id1));

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getStatus()).isEqualTo("AGENT_CONFIRMED");
        assertThat(responses.get(1).getStatus()).isEqualTo("VESSEL_OPERATOR_CONFIRMED");
        assertThat(responses).allSatisfy(resp -> {
            assertThat(resp.isLocked()).isFalse();
            assertThat(resp.getLockedAt()).isNull();
            assertThat(resp.getLockedUntil()).isNull();
            assertThat(resp.getConfirmedAt()).isEqualTo(now);
            assertThat(resp.getApprovedBy()).isEqualTo(approverId);
            assertThat(resp.getSpeciesName()).isEqualTo("Yellowfin Tuna");
        });
    }

    @Test
    void confirmProcurements_validatesEmptyMissingConfirmedAndExpired() {
        assertThatThrownBy(() -> service.confirmProcurements(List.of()))
                .isInstanceOf(BadRequestException.class);

        UUID missingId = UUID.randomUUID();
        when(procurementRepository.findAllById(Set.of(missingId))).thenReturn(List.of());
        when(procurementCancellationRepository.existsByProcurementId(missingId)).thenReturn(false);

        assertThatThrownBy(() -> service.confirmProcurements(List.of(missingId)))
                .isInstanceOf(ResourceNotFoundException.class);

        UUID confirmedId = UUID.randomUUID();
        Procurement confirmed = new Procurement();
        confirmed.setId(confirmedId);
        confirmed.setStatus("AGENT_CONFIRMED");
        when(procurementRepository.findAllById(Set.of(confirmedId))).thenReturn(List.of(confirmed));

        assertThatThrownBy(() -> service.confirmProcurements(List.of(confirmedId)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already confirmed");

        UUID expiredId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);
        Procurement expired = procurement(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "1000.000", "300.000", "-700.000", "500.000", "AGENT_RESERVED", now.minusMinutes(1));
        expired.setId(expiredId);
        when(procurementRepository.findAllById(Set.of(expiredId))).thenReturn(List.of(expired));

        assertThatThrownBy(() -> service.confirmProcurements(List.of(expiredId)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("expired");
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
                "0.000", "AGENT_CONFIRMED", null);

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
        assertThat(response.getProcurements().get(1).getStatus()).isEqualTo("AGENT_CONFIRMED");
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
        expired.setReasons(List.of("Ice melt"));

        Procurement previousConfirmed = procurement(vesselId, tripId, speciesId, "1000.000", "200.000", "-800.000",
                "800.000", "AGENT_CONFIRMED", null);
        previousConfirmed.setCatchId(expired.getCatchId());

        when(procurementRepository.findByIdAndTripIdAndVesselId(procurementId, tripId, vesselId))
                .thenReturn(Optional.of(expired));
        when(procurementCancellationRepository.existsByProcurementId(procurementId)).thenReturn(false);
        when(procurementRepository.findConfirmedByCatchIdOrderByConfirmedAtDesc(expired.getCatchId()))
                .thenReturn(List.of(previousConfirmed));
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
        assertThat(response.getReasons()).containsExactly("Ice melt");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ProcurementCancellation>> captor = ArgumentCaptor.forClass(List.class);
        verify(procurementCancellationRepository).saveAll(captor.capture());
        assertThat(captor.getValue().get(0).getReasons()).containsExactly("Ice melt");
        verify(procurementRepository).deleteAllInBatch(List.of(expired));
        verify(procurementRepository).flush();

        UUID missingId = UUID.randomUUID();
        when(procurementRepository.findByIdAndTripIdAndVesselId(missingId, tripId, vesselId))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getProcurementByTripVesselAndId(tripId, vesselId, missingId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void cancelProcurement_deletesFromProcurementArchivesCancellationWithReasonsAndRollsBack() {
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
        reserved.setComment("Harbour bay 1");
        reserved.setLockedAt(now.minusMinutes(10));
        reserved.setReasons(List.of("Moisture / ice loss"));

        Procurement previousConfirmed = procurement(vesselId, tripId, speciesId, "1000.000", "200.000", "-800.000",
                "800.000", "AGENT_CONFIRMED", null);
        previousConfirmed.setId(previousId);
        previousConfirmed.setCatchId(catchId);

        when(procurementRepository.findById(reservedId)).thenReturn(Optional.of(reserved));
        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.empty());
        when(procurementCancellationRepository.existsByProcurementId(reservedId)).thenReturn(false);
        when(procurementRepository.findConfirmedByCatchIdOrderByConfirmedAtDesc(catchId))
                .thenReturn(List.of(previousConfirmed));
        when(procurementRepository.sumConfirmedWeightByCatchId(catchId)).thenReturn(new BigDecimal("200.000"));

        CancelProcurementResponse response = service.cancelProcurement(
                reservedId,
                CancelProcurementRequest.builder().cancelledReason("Agent changed mind").build());

        assertThat(response.getProcurementId()).isEqualTo(reservedId);
        assertThat(response.getStatus()).isEqualTo("CANCELLED");
        assertThat(response.getCancelledReason()).isEqualTo("Agent changed mind");
        assertThat(response.getReasons()).containsExactly("Moisture / ice loss");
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
        ProcurementCancellation archived = captor.getValue().get(0);
        assertThat(archived.getProcurementId()).isEqualTo(reservedId);
        assertThat(archived.getBuyerId()).isEqualTo(reserved.getBuyerId());
        assertThat(archived.getSellerId()).isEqualTo(reserved.getSellerId());
        assertThat(archived.getSpeciesId()).isEqualTo(speciesId);
        assertThat(archived.getVesselId()).isEqualTo(vesselId);
        assertThat(archived.getTripId()).isEqualTo(tripId);
        assertThat(archived.getCatchId()).isEqualTo(catchId);
        assertThat(archived.getEstimatedWeightByCaptain()).isEqualByComparingTo("1000.000");
        assertThat(archived.getActualWeight()).isEqualByComparingTo("300.000");
        assertThat(archived.getVariance()).isEqualByComparingTo("-700.000");
        assertThat(archived.getAvailableQuantity()).isEqualByComparingTo("500.000");
        assertThat(archived.getComment()).isEqualTo("Harbour bay 1");
        assertThat(archived.getLockedAt()).isEqualTo(reserved.getLockedAt());
        assertThat(archived.getLockedUntil()).isEqualTo(reserved.getLockedUntil());
        assertThat(archived.getStatus()).isEqualTo("CANCELLED");
        assertThat(archived.getCancelledReason()).isEqualTo("Agent changed mind");
        assertThat(archived.getReasons()).containsExactly("Moisture / ice loss");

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
        when(procurementRepository.findConfirmedByCatchIdOrderByConfirmedAtDesc(catchId)).thenReturn(List.of());
        when(procurementRepository.sumConfirmedWeightByCatchId(catchId)).thenReturn(BigDecimal.ZERO);

        UUID cancellerId = UUID.randomUUID();
        UUID captainId = UUID.randomUUID();
        setJwtRoleAndUserId("AGENT", cancellerId);
        reserved.setCaptainId(captainId);

        CancelProcurementResponse response = service.cancelProcurement(
                reservedId,
                CancelProcurementRequest.builder()
                        .cancelledReason("Cancelled first reserve")
                        .reasons(List.of("Wrong weight entered"))
                        .build());

        assertThat(response.getPreviousProcurementId()).isNull();
        assertThat(response.getEstimatedWeightByCaptain()).isEqualByComparingTo("1000.000");
        assertThat(response.getActualWeight()).isEqualByComparingTo("0.000");
        assertThat(response.getVariance()).isEqualByComparingTo("0.000");
        assertThat(response.getAvailableQuantity()).isEqualByComparingTo("1000.000");
        assertThat(response.getCaptainId()).isEqualTo(captainId);
        assertThat(response.getCanceledBy()).isEqualTo(cancellerId);
        assertThat(response.getReasons()).containsExactly("Wrong weight entered");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ProcurementCancellation>> captor = ArgumentCaptor.forClass(List.class);
        verify(procurementCancellationRepository).saveAll(captor.capture());
        assertThat(captor.getValue().get(0).getCaptainId()).isEqualTo(captainId);
        assertThat(captor.getValue().get(0).getCanceledBy()).isEqualTo(cancellerId);
    }

    @Test
    void cancelProcurement_guardsConfirmedAlreadyCancelledAndMissing() {
        UUID confirmedId = UUID.randomUUID();
        Procurement confirmed = new Procurement();
        confirmed.setId(confirmedId);
        confirmed.setStatus("AGENT_CONFIRMED");
        when(procurementRepository.findById(confirmedId)).thenReturn(Optional.of(confirmed));

        assertThatThrownBy(() -> service.cancelProcurement(confirmedId,
                CancelProcurementRequest.builder().cancelledReason("reason").build()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("AGENT_CONFIRMED");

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
    void cancelProcurements_batchCancelsWithTokenCanceledByAndMandatoryReason() {
        UUID cancellerId = UUID.randomUUID();
        UUID captainId = UUID.randomUUID();
        setJwtRoleAndUserId("AGENT", cancellerId);

        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();
        UUID id1 = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);

        Procurement reserved = procurement(vesselId, tripId, speciesId, "1000.000", "250.000", "-750.000",
                "750.000", "AGENT_RESERVED", now.plusMinutes(20));
        reserved.setId(id1);
        reserved.setCatchId(catchId);
        reserved.setCaptainId(captainId);
        reserved.setReasons(List.of("Moisture / ice loss"));

        when(procurementRepository.findAllById(Set.of(id1))).thenReturn(List.of(reserved));
        when(procurementCancellationRepository.existsByProcurementId(id1)).thenReturn(false);
        when(catchRepository.findByIdForUpdate(catchId)).thenReturn(Optional.empty());
        when(procurementRepository.findConfirmedByCatchIdOrderByConfirmedAtDesc(catchId)).thenReturn(List.of());
        when(procurementRepository.sumConfirmedWeightByCatchId(catchId)).thenReturn(BigDecimal.ZERO);

        List<CancelProcurementResponse> result = service.cancelProcurements(List.of(id1), "  Customer withdrew offer  ");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getProcurementId()).isEqualTo(id1);
        assertThat(result.get(0).getStatus()).isEqualTo("CANCELLED");
        assertThat(result.get(0).getCancelledReason()).isEqualTo("Customer withdrew offer");
        assertThat(result.get(0).getCaptainId()).isEqualTo(captainId);
        assertThat(result.get(0).getCanceledBy()).isEqualTo(cancellerId);
        assertThat(result.get(0).getAvailableQuantity()).isEqualByComparingTo("1000.000");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ProcurementCancellation>> captor = ArgumentCaptor.forClass(List.class);
        verify(procurementCancellationRepository).saveAll(captor.capture());
        assertThat(captor.getValue().get(0).getCanceledBy()).isEqualTo(cancellerId);
        assertThat(captor.getValue().get(0).getCancelledReason()).isEqualTo("Customer withdrew offer");

        assertThatThrownBy(() -> service.cancelProcurements(List.of(id1), "   "))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cancelledReason");
    }

    @Test
    void releaseExpiredLocks_archivesExpiredReservationsAndDeletesFromProcurement() {
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);
        Procurement expired = procurement(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "1000.000", "300.000", "-700.000", "500.000", "AGENT_RESERVED", now.minusMinutes(5));
        expired.setReasons(List.of("Moisture / ice loss"));

        when(procurementRepository.findAllExpiredReservations(now)).thenReturn(List.of(expired));
        when(procurementCancellationRepository.existsByProcurementId(expired.getId())).thenReturn(false);

        int count = service.releaseExpiredLocks();

        assertThat(count).isEqualTo(1);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ProcurementCancellation>> captor = ArgumentCaptor.forClass(List.class);
        verify(procurementCancellationRepository).saveAll(captor.capture());
        assertThat(captor.getValue().get(0).getCancelledReason()).isEqualTo("Cancelled due to 30 minutes lock");
        assertThat(captor.getValue().get(0).getCanceledBy()).isNull();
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
        record.setReasons(List.of("Moisture / ice loss"));
        record.setCancelledAt(OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC));

        when(procurementCancellationRepository.findByProcurementId(procurementId)).thenReturn(Optional.of(record));
        List<ProcurementCancellationResponse> filtered = service.getCancellations(procurementId);
        assertThat(filtered).hasSize(1);
        assertThat(filtered.get(0).getProcurementId()).isEqualTo(procurementId);
        assertThat(filtered.get(0).getReasons()).containsExactly("Moisture / ice loss");

        when(procurementCancellationRepository.findAllByOrderByCancelledAtDesc()).thenReturn(List.of(record));
        List<ProcurementCancellationResponse> all = service.getCancellations(null);
        assertThat(all).hasSize(1);
    }

    @Test
    void generateLotsForVesselAndTrip_assignsSpeciesWiseLotIdsAndConfirmsReservedRows() {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID species1 = UUID.randomUUID();
        UUID species2 = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);

        Procurement p1 = procurement(vesselId, tripId, species1, "1000.000", "824.500", "-175.500",
                "175.500", "AGENT_RESERVED", now.plusMinutes(20));
        p1.setBuyerId(buyerId);
        p1.setSellerId(sellerId);
        Procurement p2 = procurement(vesselId, tripId, species2, "500.000", "500.000", "0.000",
                "0.000", "AGENT_RESERVED", now.plusMinutes(20));
        p2.setBuyerId(buyerId);
        p2.setSellerId(sellerId);

        when(procurementRepository.findByVesselIdAndTripId(vesselId, tripId, null, buyerId))
                .thenReturn(List.of(p1, p2));
        when(procurementRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(speciesLookupService.findSpeciesNamesByIds(any()))
                .thenReturn(Map.of(species1, "Yellowfin Tuna", species2, "Indian Mackerel"));

        VesselTripProcurementsResponse response = service.generateLotsForVesselAndTrip(
                vesselId, tripId, buyerId, sellerId, List.of(species1, species2));

        assertThat(response.getTotalRecords()).isEqualTo(2);
        ProcurementResponse r1 = response.getProcurements().get(0);
        ProcurementResponse r2 = response.getProcurements().get(1);

        assertThat(r1.getLotId()).startsWith("LOT-20261207-");
        assertThat(r2.getLotId()).startsWith("LOT-20261207-");
        assertThat(r1.getLotId()).isNotEqualTo(r2.getLotId());
        assertThat(r1.getStatus()).isEqualTo("AGENT_RESERVED");
        assertThat(r1.isLocked()).isTrue();
        assertThat(r1.getLockedUntil()).isEqualTo(now.plusMinutes(20));
        assertThat(r1.getConfirmedAt()).isNull();
    }

    @Test
    void generateLotsForVesselAndTrip_throwsNotFoundWhenEmpty() {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();

        when(procurementRepository.findByVesselIdAndTripId(vesselId, tripId, null, buyerId))
                .thenReturn(List.of());

        assertThatThrownBy(() -> service.generateLotsForVesselAndTrip(vesselId, tripId, buyerId, sellerId, List.of(speciesId)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getLotsByVesselTripAndBuyer_enrichesVesselTripBuyerSellerSpeciesAndCatch() {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();

        Procurement p = procurement(vesselId, tripId, speciesId, "250.000", "240.000", "-10.000",
                "10.000", "AGENT_RESERVED", OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC).plusMinutes(15));
        p.setBuyerId(buyerId);
        p.setSellerId(sellerId);
        p.setCatchId(catchId);
        p.setLotId("LOT-20261208-A1B2C3D4");

        CatchRecord cr = catchRecord(catchId, tripId, speciesId, "250.000", CatchStatus.SUBMITTED);
        ProcurementLookupService lookupService = mock(ProcurementLookupService.class);
        ProcurementServiceImpl enrichedService = new ProcurementServiceImpl(
                procurementRepository,
                procurementCancellationRepository,
                catchRepository,
                new ProcurementMapper(),
                speciesLookupService,
                lookupService,
                FIXED_CLOCK
        );

        when(procurementRepository.findLotsByVesselIdAndTripIdAndBuyerId(vesselId, tripId, buyerId))
                .thenReturn(List.of(p));
        when(lookupService.findVesselById(vesselId)).thenReturn(Map.of("name", "FV Sagar Jyoti"));
        when(lookupService.findTripById(tripId)).thenReturn(Map.of("tripNo", "TRP-20261204-620BD7"));
        when(lookupService.findUsersByIds(any())).thenReturn(Map.of(
                buyerId, Map.of("fullName", "Buyer One"),
                sellerId, Map.of("fullName", "Seller One")
        ));
        when(speciesLookupService.findSpeciesNamesByIds(any())).thenReturn(Map.of(speciesId, "Indian mackerel"));
        when(catchRepository.findAllById(any())).thenReturn(List.of(cr));

        var result = enrichedService.getLotsByVesselTripAndBuyer(vesselId, tripId, buyerId);

        assertThat(result.getVessel()).containsEntry("name", "FV Sagar Jyoti");
        assertThat(result.getTrip()).containsEntry("tripNo", "TRP-20261204-620BD7");
        assertThat(result.getBuyer()).containsEntry("fullName", "Buyer One");
        assertThat(result.getTotalLots()).isEqualTo(1);
        assertThat(result.getTotalActualWeight()).isEqualByComparingTo("240.000");
        assertThat(result.getLots().get(0).getLotId()).isEqualTo("LOT-20261208-A1B2C3D4");
        assertThat(result.getLots().get(0).getSpeciesName()).isEqualTo("Indian mackerel");
        assertThat(result.getLots().get(0).getSeller()).containsEntry("fullName", "Seller One");
        assertThat(result.getLots().get(0).getCatchRecord()).containsEntry("catchNo", "CAT-20261207-ABC123");
    }

    @Test
    void getByLotId_enrichesVesselTripBuyerSellerSpeciesAndCatchDetails() {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();
        String lotId = "LOT-20261208-A1B2C3D4";

        Procurement p = procurement(vesselId, tripId, speciesId, "250.000", "240.000", "-10.000",
                "10.000", "AGENT_CONFIRMED", null);
        p.setBuyerId(buyerId);
        p.setSellerId(sellerId);
        p.setCatchId(catchId);
        p.setLotId(lotId);

        CatchRecord cr = catchRecord(catchId, tripId, speciesId, "250.000", CatchStatus.SUBMITTED);
        ProcurementLookupService lookupService = mock(ProcurementLookupService.class);
        ProcurementServiceImpl enrichedService = new ProcurementServiceImpl(
                procurementRepository,
                procurementCancellationRepository,
                catchRepository,
                new ProcurementMapper(),
                speciesLookupService,
                lookupService,
                FIXED_CLOCK
        );

        when(procurementRepository.findByLotId(lotId)).thenReturn(List.of(p));
        when(lookupService.findVesselById(vesselId)).thenReturn(Map.of(
                "vesselId", vesselId,
                "name", "FV Sagar Jyoti",
                "registrationNo", "IND-KL-01"
        ));
        when(lookupService.findTripById(tripId)).thenReturn(Map.of(
                "tripId", tripId,
                "tripNo", "TRP-20261204-620BD7",
                "captainName", "R. Menon"
        ));
        when(lookupService.findUsersByIds(any())).thenReturn(Map.of(
                buyerId, Map.of("fullName", "Buyer One"),
                sellerId, Map.of("fullName", "Seller One")
        ));
        when(lookupService.findSpeciesByIds(Set.of(speciesId))).thenReturn(Map.of(
                speciesId, Map.of("speciesId", speciesId, "faoCode", "RAG", "commonName", "Indian mackerel", "speciesName", "Indian mackerel")
        ));
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(speciesId)))
                .thenReturn(Map.of(speciesId, "Indian mackerel"));
        when(catchRepository.findAllById(Set.of(catchId))).thenReturn(List.of(cr));

        var result = enrichedService.getByLotId(lotId);

        assertThat(result.getLotId()).isEqualTo(lotId);
        assertThat(result.getVesselId()).isEqualTo(vesselId);
        assertThat(result.getVesselName()).isEqualTo("FV Sagar Jyoti");
        assertThat(result.getVessel()).containsEntry("registrationNo", "IND-KL-01");
        assertThat(result.getTripId()).isEqualTo(tripId);
        assertThat(result.getTripNo()).isEqualTo("TRP-20261204-620BD7");
        assertThat(result.getTrip()).containsEntry("captainName", "R. Menon");
        assertThat(result.getBuyerId()).isEqualTo(buyerId);
        assertThat(result.getBuyer()).containsEntry("fullName", "Buyer One");
        assertThat(result.getSellerId()).isEqualTo(sellerId);
        assertThat(result.getSeller()).containsEntry("fullName", "Seller One");
        assertThat(result.getSpeciesId()).isEqualTo(speciesId);
        assertThat(result.getSpeciesName()).isEqualTo("Indian mackerel");
        assertThat(result.getSpecies()).containsEntry("faoCode", "RAG");
        assertThat(result.getTotalRecords()).isEqualTo(1);
        assertThat(result.getTotalEstimatedWeight()).isEqualByComparingTo("250.000");
        assertThat(result.getTotalActualWeight()).isEqualByComparingTo("240.000");
        assertThat(result.getTotalVariance()).isEqualByComparingTo("-10.000");
        assertThat(result.getTotalAvailableQuantity()).isEqualByComparingTo("10.000");
        assertThat(result.getProcurements()).hasSize(1);
        assertThat(result.getProcurements().get(0).getCatchRecord()).containsEntry("catchNo", "CAT-20261207-ABC123");

        when(procurementRepository.findByLotId("LOT-MISSING")).thenReturn(List.of());
        assertThatThrownBy(() -> enrichedService.getByLotId("LOT-MISSING"))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> enrichedService.getByLotId("  "))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void sendForPendingApproval_updatesStatusFromSellerRoleClearsLockAndSendsEmail() {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID sellerId1 = UUID.randomUUID();
        UUID sellerId2 = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();
        UUID p1Id = UUID.randomUUID();
        UUID p2Id = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);

        UUID captainId = UUID.randomUUID();
        Procurement p1 = procurement(vesselId, tripId, speciesId, "250.000", "240.000", "-10.000",
                "10.000", "AGENT_RESERVED", now.plusMinutes(20));
        p1.setId(p1Id);
        p1.setBuyerId(buyerId);
        p1.setSellerId(sellerId1);
        p1.setCaptainId(captainId);
        p1.setCatchId(catchId);
        p1.setLotId("LOT-20261209-AAAA1111");
        p1.setLockedAt(now.minusMinutes(5));

        Procurement p2 = procurement(vesselId, tripId, speciesId, "300.000", "290.000", "-10.000",
                "10.000", "AGENT_RESERVED", now.plusMinutes(20));
        p2.setId(p2Id);
        p2.setBuyerId(buyerId);
        p2.setSellerId(sellerId2);
        p2.setCatchId(catchId);
        p2.setLotId("LOT-20261209-BBBB2222");
        p2.setLockedAt(now.minusMinutes(5));

        ProcurementLookupService lookupService = mock(ProcurementLookupService.class);
        ProcurementEmailService emailService = mock(ProcurementEmailService.class);
        ProcurementServiceImpl approvalService = new ProcurementServiceImpl(
                procurementRepository,
                procurementCancellationRepository,
                catchRepository,
                new ProcurementMapper(),
                speciesLookupService,
                lookupService,
                emailService,
                FIXED_CLOCK
        );

        CatchRecord cr = catchRecord(catchId, tripId, speciesId, "250.000", CatchStatus.SUBMITTED);
        when(procurementRepository.findAllById(Set.of(p1Id, p2Id))).thenReturn(List.of(p1, p2));
        when(lookupService.findUsersByIds(any())).thenReturn(Map.of(
                sellerId1, Map.of("id", sellerId1, "role", "VESSEL_OWNER", "email", "owner@mpeda.in", "fullName", "Owner One"),
                captainId, Map.of("id", captainId, "role", "CAPTAIN", "email", "captain@mpeda.in", "fullName", "Captain One"),
                sellerId2, Map.of("id", sellerId2, "role", "VESSEL_OWNER", "email", "agent@mpeda.in", "fullName", "Seller Two"),
                buyerId, Map.of("id", buyerId, "role", "EXPORTER", "email", "buyer@mpeda.in", "fullName", "Buyer One")
        ));
        when(lookupService.findVesselById(vesselId)).thenReturn(Map.of("vesselId", vesselId, "name", "FV Sagar Jyoti"));
        when(lookupService.findTripById(tripId)).thenReturn(Map.of("tripId", tripId, "tripNo", "TRP-01"));
        when(lookupService.findSpeciesByIds(Set.of(speciesId))).thenReturn(Map.of(
                speciesId, Map.of("speciesId", speciesId, "faoCode", "RAG", "speciesName", "Indian mackerel")
        ));
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(speciesId)))
                .thenReturn(Map.of(speciesId, "Indian mackerel"));
        when(catchRepository.findAllById(Set.of(catchId))).thenReturn(List.of(cr));
        when(procurementRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        List<ProcurementResponse> result = approvalService.sendForPendingApproval(List.of(p1Id, p2Id));

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getStatus()).isEqualTo("VESSEL_OPERATOR_PENDING_APPROVAL");
        assertThat(result.get(0).getCaptainId()).isEqualTo(captainId);
        assertThat(result.get(0).isLocked()).isFalse();
        assertThat(result.get(0).getLockedAt()).isNull();
        assertThat(result.get(0).getLockedUntil()).isNull();
        assertThat(result.get(1).getStatus()).isEqualTo("AGENT_PENDING_APPROVAL");
        assertThat(result.get(1).getCaptainId()).isNull();
        assertThat(result.get(1).isLocked()).isFalse();

        ArgumentCaptor<LotDetailsResponse> lotCaptor = ArgumentCaptor.forClass(LotDetailsResponse.class);
        verify(emailService).sendPendingApprovalNotification(org.mockito.ArgumentMatchers.eq("owner@mpeda.in"), lotCaptor.capture());
        assertThat(lotCaptor.getValue().getLotId()).isEqualTo("LOT-20261209-AAAA1111");
        assertThat(lotCaptor.getValue().getVesselName()).isEqualTo("FV Sagar Jyoti");
        assertThat(lotCaptor.getValue().getTripNo()).isEqualTo("TRP-01");
        assertThat(lotCaptor.getValue().getCaptainId()).isEqualTo(captainId);
        assertThat(lotCaptor.getValue().getCaptain()).containsEntry("fullName", "Captain One");
        assertThat(lotCaptor.getValue().getProcurements()).hasSize(1);
        assertThat(lotCaptor.getValue().getProcurements().get(0).getStatus()).isEqualTo("VESSEL_OPERATOR_PENDING_APPROVAL");

        verify(emailService).sendPendingApprovalNotification(org.mockito.ArgumentMatchers.eq("captain@mpeda.in"), any(LotDetailsResponse.class));
        verify(emailService).sendPendingApprovalNotification(org.mockito.ArgumentMatchers.eq("agent@mpeda.in"), any(LotDetailsResponse.class));
    }

    @Test
    void sendForPendingApproval_whenStoredCaptainHasSameEmailAsSeller_deduplicatesEmail() {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID captainId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();
        UUID pId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);

        Procurement p = procurement(vesselId, tripId, speciesId, "250.000", "240.000", "-10.000",
                "10.000", "AGENT_RESERVED", now.plusMinutes(20));
        p.setId(pId);
        p.setBuyerId(buyerId);
        p.setSellerId(sellerId);
        p.setCaptainId(captainId);
        p.setCatchId(catchId);
        p.setLotId("LOT-20261210-CAP11111");

        ProcurementLookupService lookupService = mock(ProcurementLookupService.class);
        ProcurementEmailService emailService = mock(ProcurementEmailService.class);
        ProcurementServiceImpl approvalService = new ProcurementServiceImpl(
                procurementRepository,
                procurementCancellationRepository,
                catchRepository,
                new ProcurementMapper(),
                speciesLookupService,
                lookupService,
                emailService,
                FIXED_CLOCK
        );

        CatchRecord cr = catchRecord(catchId, tripId, speciesId, "250.000", CatchStatus.SUBMITTED);
        when(procurementRepository.findAllById(Set.of(pId))).thenReturn(List.of(p));
        when(lookupService.findUsersByIds(any())).thenReturn(Map.of(
                sellerId, Map.of("id", sellerId, "role", "VESSEL_OWNER", "email", "shared@mpeda.in", "fullName", "Owner One"),
                captainId, Map.of("id", captainId, "role", "CAPTAIN", "email", "SHARED@mpeda.in", "fullName", "Captain One"),
                buyerId, Map.of("id", buyerId, "role", "AGENT", "email", "buyer@mpeda.in", "fullName", "Buyer One")
        ));
        when(lookupService.findVesselById(vesselId)).thenReturn(Map.of("vesselId", vesselId, "name", "FV Sagar Jyoti"));
        when(lookupService.findTripById(tripId)).thenReturn(Map.of("tripId", tripId, "tripNo", "TRP-01"));
        when(lookupService.findSpeciesByIds(Set.of(speciesId))).thenReturn(Map.of(
                speciesId, Map.of("speciesId", speciesId, "speciesName", "Indian mackerel")
        ));
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(speciesId)))
                .thenReturn(Map.of(speciesId, "Indian mackerel"));
        when(catchRepository.findAllById(Set.of(catchId))).thenReturn(List.of(cr));
        when(procurementRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        List<ProcurementResponse> result = approvalService.sendForPendingApproval(List.of(pId));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getCaptainId()).isEqualTo(captainId);
        verify(emailService, org.mockito.Mockito.times(1))
                .sendPendingApprovalNotification(org.mockito.ArgumentMatchers.eq("shared@mpeda.in"), any(LotDetailsResponse.class));
    }

    @Test
    void getAllPendingApprovals_fetchesAllOrFiltersByPendingApprovalStatus() {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID captainId = UUID.randomUUID();

        Procurement p1 = procurement(vesselId, tripId, speciesId, "250.000", "240.000", "-10.000",
                "10.000", "VESSEL_OWNER_PENDING_APPROVAL", null);
        p1.setCaptainId(captainId);
        Procurement p2 = procurement(vesselId, tripId, speciesId, "300.000", "290.000", "-10.000",
                "10.000", "AGENT_PENDING_APPROVAL", null);

        when(procurementRepository.findAllPendingApproval(null, null, null, null, null, null))
                .thenReturn(List.of(p1, p2));
        when(procurementRepository.findAllPendingApproval(null, null, captainId, null, null, null))
                .thenReturn(List.of(p1));
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(speciesId)))
                .thenReturn(Map.of(speciesId, "Indian mackerel"));

        List<ProcurementResponse> all = service.getAllPendingApprovals(null, null, null, null, null);
        assertThat(all).hasSize(2);
        assertThat(all).extracting(ProcurementResponse::getStatus)
                .containsExactly("VESSEL_OWNER_PENDING_APPROVAL", "AGENT_PENDING_APPROVAL");

        List<ProcurementResponse> byCaptain = service.getAllPendingApprovals(null, null, captainId, null, null, null);
        assertThat(byCaptain).hasSize(1);
        assertThat(byCaptain.get(0).getCaptainId()).isEqualTo(captainId);

        assertThatThrownBy(() -> service.getAllPendingApprovals("CONFIRMED", null, null, null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("pending approval");
    }

    private static void setJwtRole(String role) {
        JsonNode claims = OBJECT_MAPPER.createObjectNode().put("role", role);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "user-1", null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        auth.setDetails(Map.of("claims", claims));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private static void setJwtRoleAndUserId(String role, UUID userId) {
        JsonNode claims = OBJECT_MAPPER.createObjectNode()
                .put("role", role)
                .put("id", userId.toString());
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

    @Test
    void getTodayLotsByAgent_fetchesTodayNonCancelledLotsWithFullEnrichment() {
        UUID agentId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();

        Procurement p = procurement(vesselId, tripId, speciesId, "1000.000", "824.500", "-175.500",
                "175.500", "AGENT_RESERVED", OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC).plusMinutes(15));
        p.setBuyerId(agentId);
        p.setSellerId(sellerId);
        p.setCatchId(catchId);
        p.setLotId("LOT-20261207-A1B2C3D4");

        CatchRecord cr = catchRecord(catchId, tripId, speciesId, "1000.000", CatchStatus.SUBMITTED);
        ProcurementLookupService lookupService = mock(ProcurementLookupService.class);
        ProcurementServiceImpl enrichedService = new ProcurementServiceImpl(
                procurementRepository,
                procurementCancellationRepository,
                catchRepository,
                new ProcurementMapper(),
                speciesLookupService,
                lookupService,
                FIXED_CLOCK
        );

        when(procurementRepository.findTodayLotsByAgent(eq(agentId), any(), any()))
                .thenReturn(List.of(p));
        when(lookupService.findVesselsByIds(any())).thenReturn(Map.of(vesselId, Map.of("name", "FV Sagar Jyoti")));
        when(lookupService.findTripsByIds(any())).thenReturn(Map.of(tripId, Map.of("tripNo", "TRP-20261204-620BD7")));
        when(lookupService.findUsersByIds(any())).thenReturn(Map.of(
                agentId, Map.of("fullName", "Agent One"),
                sellerId, Map.of("fullName", "Seller One")
        ));
        when(speciesLookupService.findSpeciesNamesByIds(any())).thenReturn(Map.of(speciesId, "Yellowfin Tuna"));
        when(catchRepository.findAllById(any())).thenReturn(List.of(cr));

        var result = enrichedService.getTodayLotsByAgent(agentId, null);

        assertThat(result.getAgentId()).isEqualTo(agentId);
        assertThat(result.getAgent()).containsEntry("fullName", "Agent One");
        assertThat(result.getTotalLots()).isEqualTo(1);
        assertThat(result.getTotalActualWeight()).isEqualByComparingTo("824.500");
        assertThat(result.getLots().get(0).getLotId()).isEqualTo("LOT-20261207-A1B2C3D4");
        assertThat(result.getLots().get(0).getVessel()).containsEntry("name", "FV Sagar Jyoti");
        assertThat(result.getLots().get(0).getTrip()).containsEntry("tripNo", "TRP-20261204-620BD7");
        assertThat(result.getLots().get(0).getSeller()).containsEntry("fullName", "Seller One");
        assertThat(result.getLots().get(0).getSpeciesName()).isEqualTo("Yellowfin Tuna");
        assertThat(result.getLots().get(0).getCatchRecord()).containsEntry("catchNo", "CAT-20261207-ABC123");
    }
}
