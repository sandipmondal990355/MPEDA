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
import com.mpeda.app.sevice.ProcurementService;
import com.mpeda.app.sevice.SpeciesLookupService;
import com.mpeda.app.utils.QuantityUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ProcurementServiceImpl implements ProcurementService {

    public static final long LOCK_DURATION_MINUTES = 30L;

    private final ProcurementRepository procurementRepository;
    private final CatchRecordRepository catchRepository;
    private final ProcurementMapper procurementMapper;
    private final SpeciesLookupService speciesLookupService;
    private final Clock clock;

    @Autowired
    public ProcurementServiceImpl(ProcurementRepository procurementRepository,
                                  CatchRecordRepository catchRepository,
                                  ProcurementMapper procurementMapper,
                                  SpeciesLookupService speciesLookupService) {
        this(procurementRepository, catchRepository, procurementMapper, speciesLookupService, Clock.systemUTC());
    }

    ProcurementServiceImpl(ProcurementRepository procurementRepository,
                           CatchRecordRepository catchRepository,
                           ProcurementMapper procurementMapper,
                           SpeciesLookupService speciesLookupService,
                           Clock clock) {
        this.procurementRepository = procurementRepository;
        this.catchRepository = catchRepository;
        this.procurementMapper = procurementMapper;
        this.speciesLookupService = speciesLookupService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ProcurementResponse createProcurement(CreateProcurementRequest request) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        ProcurementStatus targetStatus = request.getStatus() != null
                ? request.getStatus()
                : ProcurementStatus.RESERVED;

        if (targetStatus == ProcurementStatus.CANCELLED) {
            throw new BadRequestException("Cannot create a procurement record in CANCELLED status");
        }

        // Acquire row-level write lock on the catch record to serialize concurrent procurement attempts
        CatchRecord catchRecord = catchRepository.findByIdForUpdate(request.getCatchId())
                .orElseThrow(() -> ResourceNotFoundException.of("Catch", request.getCatchId()));

        if (!catchRecord.getTripId().equals(request.getTripId())) {
            throw new BadRequestException("Catch " + request.getCatchId()
                    + " does not belong to trip " + request.getTripId());
        }
        if (!catchRecord.getSpeciesId().equals(request.getSpeciesId())) {
            throw new BadRequestException("Catch " + request.getCatchId()
                    + " does not match species " + request.getSpeciesId());
        }
        if (catchRecord.getStatus() == CatchStatus.REJECTED || catchRecord.getStatus() == CatchStatus.CLOSED) {
            throw new ConflictException("Catch " + request.getCatchId()
                    + " cannot be procured in status " + catchRecord.getStatus());
        }

        // Release any expired 30-minute locks on this catch before evaluating lock status
        procurementRepository.expireReservationsForCatch(request.getCatchId(), now);

        List<Procurement> activeReserved = procurementRepository.findByCatchIdAndStatus(
                request.getCatchId(), ProcurementStatus.RESERVED);
        for (Procurement locked : activeReserved) {
            if (locked.getLockedUntil() == null || locked.getLockedUntil().isAfter(now)) {
                throw new ConflictException("Catch " + request.getCatchId()
                        + " is currently locked by RESERVED procurement " + locked.getId()
                        + " until " + locked.getLockedUntil());
            }
        }

        BigDecimal estimated = QuantityUtils.qty(request.getEstimatedWeightByCaptain() != null
                ? request.getEstimatedWeightByCaptain()
                : catchRecord.getQuantity());
        BigDecimal actual = QuantityUtils.qty(request.getActualWeight());
        BigDecimal variance = QuantityUtils.qty(actual.subtract(estimated));

        BigDecimal alreadyConfirmed = procurementRepository.sumConfirmedWeightByCatchId(request.getCatchId());
        if (alreadyConfirmed == null) {
            alreadyConfirmed = BigDecimal.ZERO;
        }
        BigDecimal remainingBefore = estimated.subtract(alreadyConfirmed);
        if (alreadyConfirmed.compareTo(BigDecimal.ZERO) > 0 && remainingBefore.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ConflictException("No available quantity remaining for catch " + request.getCatchId());
        }

        BigDecimal availableQuantity = request.getAvailableQuantity() != null
                ? QuantityUtils.qty(request.getAvailableQuantity())
                : QuantityUtils.qty(remainingBefore.subtract(actual).max(BigDecimal.ZERO));

        Procurement entity = new Procurement();
        entity.setBuyerId(request.getBuyerId());
        entity.setSellerId(request.getSellerId());
        entity.setSpeciesId(request.getSpeciesId());
        entity.setVesselId(request.getVesselId());
        entity.setTripId(request.getTripId());
        entity.setCatchId(request.getCatchId());
        entity.setEstimatedWeightByCaptain(estimated);
        entity.setActualWeight(actual);
        entity.setVariance(variance);
        entity.setAvailableQuantity(availableQuantity);
        entity.setRemarks(blankToNull(request.getRemarks()));
        entity.setComment(blankToNull(request.getComment()));
        entity.setSupportingEvidence(normalizeEvidence(request.getSupportingEvidence()));
        entity.setStatus(targetStatus);

        if (targetStatus == ProcurementStatus.RESERVED) {
            entity.setLockedAt(now);
            entity.setLockedUntil(now.plusMinutes(LOCK_DURATION_MINUTES));
        } else {
            entity.setLockedAt(null);
            entity.setLockedUntil(null);
            entity.setConfirmedAt(now);
        }

        Procurement saved = procurementRepository.save(entity);
        return enrichSpeciesName(procurementMapper.toResponse(saved, now));
    }

    @Override
    @Transactional
    public VesselTripProcurementsResponse getProcurementsByVesselAndTrip(UUID vesselId,
                                                                         UUID tripId,
                                                                         ProcurementStatus status,
                                                                         UUID buyerId) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        procurementRepository.expireReservationsForVesselAndTrip(vesselId, tripId, now);

        List<Procurement> records = procurementRepository.findByVesselIdAndTripId(vesselId, tripId, status, buyerId);
        List<ProcurementResponse> responses = enrichSpeciesNames(
                records.stream().map(p -> procurementMapper.toResponse(p, now)).toList());

        BigDecimal totalEstimated = QuantityUtils.qty(
                records.stream()
                        .map(Procurement::getEstimatedWeightByCaptain)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal totalActual = QuantityUtils.qty(
                records.stream()
                        .map(Procurement::getActualWeight)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal totalVariance = QuantityUtils.qty(
                records.stream()
                        .map(Procurement::getVariance)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));

        return VesselTripProcurementsResponse.builder()
                .vesselId(vesselId)
                .tripId(tripId)
                .totalRecords(responses.size())
                .totalEstimatedWeight(totalEstimated)
                .totalActualWeight(totalActual)
                .totalVariance(totalVariance)
                .procurements(responses)
                .build();
    }

    @Override
    @Transactional
    public ProcurementResponse getProcurementByTripVesselAndId(UUID tripId, UUID vesselId, UUID procurementId) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        Procurement entity = procurementRepository.findByIdAndTripIdAndVesselId(procurementId, tripId, vesselId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Procurement not found with id: " + procurementId
                                + " for trip: " + tripId + " and vessel: " + vesselId));

        if (entity.getStatus() == ProcurementStatus.RESERVED
                && entity.getLockedUntil() != null
                && !entity.getLockedUntil().isAfter(now)) {
            entity.setStatus(ProcurementStatus.CANCELLED);
            entity.setLockedUntil(null);
            entity = procurementRepository.save(entity);
        }

        return enrichSpeciesName(procurementMapper.toResponse(entity, now));
    }

    @Override
    @Scheduled(
            fixedDelayString = "${procurement.lock-cleanup-ms:60000}",
            initialDelayString = "${procurement.lock-cleanup-initial-delay-ms:60000}"
    )
    @Transactional
    public int releaseExpiredLocks() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        int released = procurementRepository.expireAllStaleReservations(now);
        if (released > 0) {
            log.info("Released {} expired procurement reservation lock(s) at {}", released, now);
        }
        return released;
    }

    private ProcurementResponse enrichSpeciesName(ProcurementResponse response) {
        if (response == null) {
            return null;
        }
        enrichSpeciesNames(List.of(response));
        return response;
    }

    private List<ProcurementResponse> enrichSpeciesNames(List<ProcurementResponse> responses) {
        if (responses == null || responses.isEmpty()) {
            return responses;
        }
        Set<UUID> speciesIds = responses.stream()
                .map(ProcurementResponse::getSpeciesId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (speciesIds.isEmpty()) {
            return responses;
        }
        Map<UUID, String> speciesNames = speciesLookupService.findSpeciesNamesByIds(speciesIds);
        for (ProcurementResponse response : responses) {
            UUID speciesId = response.getSpeciesId();
            if (speciesId != null) {
                response.setSpeciesName(speciesNames.get(speciesId));
            }
        }
        return responses;
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private static List<String> normalizeEvidence(List<String> evidence) {
        if (evidence == null || evidence.isEmpty()) {
            return new ArrayList<>();
        }
        return evidence.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
