package com.mpeda.app.sevice.impl;

import com.mpeda.app.dto.logistics.LogisticsLotItem;
import com.mpeda.app.dto.procurement.AgentDailyLotItemResponse;
import com.mpeda.app.dto.procurement.AgentDailyLotsResponse;
import com.mpeda.app.dto.procurement.CancelProcurementRequest;
import com.mpeda.app.dto.procurement.CancelProcurementResponse;
import com.mpeda.app.dto.procurement.CatchLotItemResponse;
import com.mpeda.app.dto.procurement.CatchLotsSummaryResponse;
import com.mpeda.app.dto.procurement.CreateProcurementRequest;
import com.mpeda.app.dto.procurement.ExporterDailyLotsResponse;
import com.mpeda.app.dto.procurement.ExporterSegregatedLotsResponse;
import com.mpeda.app.dto.procurement.LotDetailsResponse;
import com.mpeda.app.dto.procurement.ProcurementCancellationResponse;
import com.mpeda.app.dto.procurement.ProcurementResponse;
import com.mpeda.app.dto.procurement.VesselTripProcurementsResponse;
import com.mpeda.app.entity.CatchRecord;
import com.mpeda.app.entity.Logistics;
import com.mpeda.app.entity.Procurement;
import com.mpeda.app.entity.ProcurementCancellation;
import com.mpeda.app.enums.CatchStatus;
import com.mpeda.app.enums.ProcurementStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.mapper.ProcurementMapper;
import com.mpeda.app.repository.CatchRecordRepository;
import com.mpeda.app.repository.LogisticsRepository;
import com.mpeda.app.repository.ProcurementCancellationRepository;
import com.mpeda.app.repository.ProcurementRepository;
import com.mpeda.app.security.SecurityUtils;
import com.mpeda.app.sevice.ProcurementEmailService;
import com.mpeda.app.sevice.ProcurementLookupService;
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
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ProcurementServiceImpl implements ProcurementService {

    public static final long LOCK_DURATION_MINUTES = 30L;
    public static final String EXPIRED_LOCK_REASON = "Cancelled due to 30 minutes lock";

    private final ProcurementRepository procurementRepository;
    private final ProcurementCancellationRepository procurementCancellationRepository;
    private final CatchRecordRepository catchRepository;
    private final ProcurementMapper procurementMapper;
    private final SpeciesLookupService speciesLookupService;
    private final ProcurementLookupService procurementLookupService;
    private final ProcurementEmailService procurementEmailService;
    private final LogisticsRepository logisticsRepository;
    private final Clock clock;

    @Autowired
    public ProcurementServiceImpl(ProcurementRepository procurementRepository,
                                  ProcurementCancellationRepository procurementCancellationRepository,
                                  CatchRecordRepository catchRepository,
                                  ProcurementMapper procurementMapper,
                                  SpeciesLookupService speciesLookupService,
                                  ProcurementLookupService procurementLookupService,
                                  ProcurementEmailService procurementEmailService,
                                  LogisticsRepository logisticsRepository) {
        this(procurementRepository, procurementCancellationRepository, catchRepository,
                procurementMapper, speciesLookupService, procurementLookupService, procurementEmailService,
                logisticsRepository, Clock.systemUTC());
    }

    ProcurementServiceImpl(ProcurementRepository procurementRepository,
                           ProcurementCancellationRepository procurementCancellationRepository,
                           CatchRecordRepository catchRepository,
                           ProcurementMapper procurementMapper,
                           SpeciesLookupService speciesLookupService,
                           Clock clock) {
        this(procurementRepository, procurementCancellationRepository, catchRepository,
                procurementMapper, speciesLookupService, null, null, null, clock);
    }

    ProcurementServiceImpl(ProcurementRepository procurementRepository,
                           ProcurementCancellationRepository procurementCancellationRepository,
                           CatchRecordRepository catchRepository,
                           ProcurementMapper procurementMapper,
                           SpeciesLookupService speciesLookupService,
                           ProcurementLookupService procurementLookupService,
                           Clock clock) {
        this(procurementRepository, procurementCancellationRepository, catchRepository,
                procurementMapper, speciesLookupService, procurementLookupService, null, null, clock);
    }

    ProcurementServiceImpl(ProcurementRepository procurementRepository,
                           ProcurementCancellationRepository procurementCancellationRepository,
                           CatchRecordRepository catchRepository,
                           ProcurementMapper procurementMapper,
                           SpeciesLookupService speciesLookupService,
                           ProcurementLookupService procurementLookupService,
                           ProcurementEmailService procurementEmailService,
                           LogisticsRepository logisticsRepository,
                           Clock clock) {
        this.procurementRepository = procurementRepository;
        this.procurementCancellationRepository = procurementCancellationRepository;
        this.catchRepository = catchRepository;
        this.procurementMapper = procurementMapper;
        this.speciesLookupService = speciesLookupService;
        this.procurementLookupService = procurementLookupService;
        this.procurementEmailService = procurementEmailService;
        this.logisticsRepository = logisticsRepository;
        this.clock = clock;
    }

    ProcurementServiceImpl(ProcurementRepository procurementRepository,
                           ProcurementCancellationRepository procurementCancellationRepository,
                           CatchRecordRepository catchRepository,
                           ProcurementMapper procurementMapper,
                           SpeciesLookupService speciesLookupService,
                           ProcurementLookupService procurementLookupService,
                           ProcurementEmailService procurementEmailService,
                           Clock clock) {
        this(procurementRepository, procurementCancellationRepository, catchRepository,
                procurementMapper, speciesLookupService, procurementLookupService, procurementEmailService,
                null, clock);
    }

    @Override
    @Transactional
    public ProcurementResponse createProcurement(CreateProcurementRequest request) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        String requestedStatus = request.getStatus() != null && !request.getStatus().isBlank()
                ? request.getStatus().trim().toUpperCase(Locale.ROOT)
                : ProcurementStatus.RESERVED.name();

        if (!ProcurementStatus.isValidStatus(requestedStatus)) {
            throw new BadRequestException("Invalid procurement status: " + request.getStatus());
        }
        if (ProcurementStatus.CANCELLED.name().equals(requestedStatus)) {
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

        // Release and archive any expired 30-minute locks on this catch before evaluating lock status
        List<Procurement> expiredForCatch = procurementRepository.findExpiredReservationsForCatch(request.getCatchId(), now);
        archiveAndDeleteCancelledProcurements(expiredForCatch, EXPIRED_LOCK_REASON, null, null, now);

        List<Procurement> activeReserved = procurementRepository.findReservedByCatchId(request.getCatchId());
        for (Procurement locked : activeReserved) {
            if (locked.getLockedUntil() == null || locked.getLockedUntil().isAfter(now)) {
                throw new ConflictException("Catch " + request.getCatchId()
                        + " is currently locked by " + locked.getStatus() + " procurement " + locked.getId()
                        + " until " + locked.getLockedUntil());
            }
        }

        String targetStatus = resolveTargetStatus(requestedStatus);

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
        entity.setCaptainId(request.getCaptainId());
        entity.setSpeciesId(request.getSpeciesId());
        entity.setVesselId(request.getVesselId());
        entity.setTripId(request.getTripId());
        entity.setCatchId(request.getCatchId());
        entity.setEstimatedWeightByCaptain(estimated);
        entity.setActualWeight(actual);
        entity.setVariance(variance);
        entity.setAvailableQuantity(availableQuantity);
        entity.setReasons(normalizeReasons(request.getReasons()));
        entity.setComment(blankToNull(request.getComment()));
        entity.setStatus(targetStatus);

        if (ProcurementStatus.isReservedStatus(targetStatus)) {
            entity.setLockedAt(now);
            entity.setLockedUntil(now.plusMinutes(LOCK_DURATION_MINUTES));
            entity.setApprovedBy(null);
        } else {
            entity.setLockedAt(null);
            entity.setLockedUntil(null);
            entity.setConfirmedAt(now);
            entity.setApprovedBy(SecurityUtils.getCurrentUserId().orElse(null));
        }

        Procurement saved = procurementRepository.save(entity);
        return enrichSpeciesName(procurementMapper.toResponse(saved, now));
    }

    @Override
    @Transactional
    public List<ProcurementResponse> confirmProcurements(List<UUID> procurementIds) {
        if (procurementIds == null || procurementIds.isEmpty()) {
            throw new BadRequestException("At least one procurementId is required");
        }
        Set<UUID> ids = new LinkedHashSet<>();
        for (UUID id : procurementIds) {
            if (id == null) {
                throw new BadRequestException("procurementIds must not contain null values");
            }
            ids.add(id);
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        Map<UUID, Procurement> byId = new LinkedHashMap<>();
        for (Procurement p : procurementRepository.findAllById(ids)) {
            byId.put(p.getId(), p);
        }

        for (UUID id : ids) {
            Procurement entity = byId.get(id);
            if (entity == null) {
                if (procurementCancellationRepository.existsByProcurementId(id)) {
                    throw new ConflictException("Procurement " + id + " is already cancelled");
                }
                throw ResourceNotFoundException.of("Procurement", id);
            }
            if (ProcurementStatus.isConfirmedStatus(entity.getStatus())) {
                throw new ConflictException("Procurement " + id + " is already confirmed");
            }
            if (entity.getLockedUntil() != null && !entity.getLockedUntil().isAfter(now)) {
                throw new ConflictException("Procurement " + id + " reservation lock has expired");
            }
        }

        UUID approvedBy = SecurityUtils.getCurrentUserId().orElse(null);
        List<Procurement> toSave = new ArrayList<>(ids.size());
        for (UUID id : ids) {
            toSave.add(applyConfirmation(byId.get(id), approvedBy, now));
        }
        List<Procurement> saved = procurementRepository.saveAll(toSave);
        return enrichSpeciesNames(saved.stream()
                .map(p -> procurementMapper.toResponse(p, now))
                .toList());
    }

    private Procurement applyConfirmation(Procurement entity, UUID approvedBy, OffsetDateTime now) {
        String confirmedStatus = ProcurementStatus.confirmedStatusForParticipants(
                entity.getSellerId(), entity.getCaptainId());
        entity.setStatus(confirmedStatus);
        entity.setLockedAt(null);
        entity.setLockedUntil(null);
        entity.setConfirmedAt(now);
        entity.setApprovedBy(approvedBy);
        return entity;
    }

    @Override
    @Transactional
    public List<ProcurementResponse> sendForPendingApproval(List<UUID> procurementIds) {
        if (procurementIds == null || procurementIds.isEmpty()) {
            throw new BadRequestException("At least one procurementId is required");
        }
        Set<UUID> ids = new LinkedHashSet<>();
        for (UUID id : procurementIds) {
            if (id == null) {
                throw new BadRequestException("procurementIds must not contain null values");
            }
            ids.add(id);
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        Map<UUID, Procurement> byId = new LinkedHashMap<>();
        for (Procurement p : procurementRepository.findAllById(ids)) {
            byId.put(p.getId(), p);
        }

        Set<UUID> userIds = new LinkedHashSet<>();
        for (UUID id : ids) {
            Procurement entity = byId.get(id);
            if (entity == null) {
                if (procurementCancellationRepository.existsByProcurementId(id)) {
                    throw new ConflictException("Procurement " + id + " is already cancelled");
                }
                throw ResourceNotFoundException.of("Procurement", id);
            }
            if (ProcurementStatus.isPendingApprovalStatus(entity.getStatus())) {
                throw new ConflictException("Procurement " + id + " is already in " + entity.getStatus() + " status");
            }
            if (ProcurementStatus.isReservedStatus(entity.getStatus())
                    && entity.getLockedUntil() != null
                    && !entity.getLockedUntil().isAfter(now)) {
                throw new ConflictException("Procurement " + id + " reservation lock has expired");
            }
            if (entity.getSellerId() != null) {
                userIds.add(entity.getSellerId());
            }
            if (entity.getCaptainId() != null) {
                userIds.add(entity.getCaptainId());
            }
        }

        Map<UUID, Map<String, Object>> lookupUsers = (procurementLookupService != null && !userIds.isEmpty())
                ? procurementLookupService.findUsersByIds(userIds)
                : Map.of();

        List<Procurement> toSave = new ArrayList<>(ids.size());
        for (UUID id : ids) {
            Procurement entity = byId.get(id);
            entity.setStatus(ProcurementStatus.pendingApprovalStatusForParticipants(
                    entity.getSellerId(), entity.getCaptainId()));
            entity.setLockedAt(null);
            entity.setLockedUntil(null);
            toSave.add(entity);
        }

        List<Procurement> saved = procurementRepository.saveAll(toSave);

        if (procurementEmailService != null) {
            Map<ApprovalLotKey, List<Procurement>> grouped = new LinkedHashMap<>();
            for (Procurement p : saved) {
                String lotKey = (p.getLotId() != null && !p.getLotId().isBlank())
                        ? p.getLotId().trim()
                        : p.getId().toString();
                grouped.computeIfAbsent(new ApprovalLotKey(p.getSellerId(), p.getCaptainId(), lotKey),
                        k -> new ArrayList<>()).add(p);
            }
            for (Map.Entry<ApprovalLotKey, List<Procurement>> entry : grouped.entrySet()) {
                UUID sellerId = entry.getKey().sellerId();
                UUID groupCaptainId = entry.getKey().captainId();
                List<Procurement> groupRecords = entry.getValue();
                LotDetailsResponse lotDetails = buildLotDetailsResponse(groupRecords, now);

                String sellerEmail = extractUserEmail(lookupUsers.get(sellerId), lotDetails.getSeller());
                String captainEmail = groupCaptainId != null
                        ? extractUserEmail(lookupUsers.get(groupCaptainId), lotDetails.getCaptain())
                        : null;

                if (sellerEmail != null || groupCaptainId == null) {
                    procurementEmailService.sendPendingApprovalNotification(sellerEmail, lotDetails);
                } else {
                    log.warn("Skipping pending-approval email for sellerId={}: seller email missing", sellerId);
                }

                if (groupCaptainId != null) {
                    if (captainEmail == null) {
                        log.warn("Skipping pending-approval email for captainId={}: captain email missing", groupCaptainId);
                    } else if (sellerEmail == null || !captainEmail.equalsIgnoreCase(sellerEmail)) {
                        procurementEmailService.sendPendingApprovalNotification(captainEmail, lotDetails);
                    }
                }
            }
        }

        return enrichSpeciesNames(saved.stream()
                .map(p -> procurementMapper.toResponse(p, now))
                .toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProcurementResponse> getAllPendingApprovals(String status,
                                                            UUID sellerId,
                                                            UUID captainId,
                                                            UUID buyerId,
                                                            UUID vesselId,
                                                            UUID tripId) {
        String normalizedStatus = null;
        if (status != null && !status.isBlank()) {
            normalizedStatus = status.trim().toUpperCase(Locale.ROOT);
            if (!ProcurementStatus.isPendingApprovalStatus(normalizedStatus)) {
                throw new BadRequestException("Invalid pending approval status filter: " + status);
            }
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Procurement> records = procurementRepository.findAllPendingApproval(
                normalizedStatus, sellerId, captainId, buyerId, vesselId, tripId);
        return enrichSpeciesNames(records.stream()
                .map(p -> procurementMapper.toResponse(p, now))
                .toList());
    }

    @Override
    @Transactional
    public VesselTripProcurementsResponse getProcurementsByVesselAndTrip(UUID vesselId,
                                                                         UUID tripId,
                                                                         String status,
                                                                         UUID buyerId) {
        String normalizedStatus = null;
        if (status != null && !status.isBlank()) {
            normalizedStatus = status.trim().toUpperCase(Locale.ROOT);
            if (!ProcurementStatus.isValidStatus(normalizedStatus)) {
                throw new BadRequestException("Invalid procurement status: " + status);
            }
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Procurement> expired = procurementRepository.findExpiredReservationsForVesselAndTrip(vesselId, tripId, now);
        archiveAndDeleteCancelledProcurements(expired, EXPIRED_LOCK_REASON, null, null, now);

        List<Procurement> records = procurementRepository.findByVesselIdAndTripId(vesselId, tripId, normalizedStatus, buyerId);
        return buildVesselTripResponse(vesselId, tripId, records, now);
    }

    @Override
    @Transactional
    public VesselTripProcurementsResponse generateLotsForVesselAndTrip(UUID vesselId,
                                                                       UUID tripId,
                                                                       UUID buyerId,
                                                                       UUID sellerId,
                                                                       List<UUID> speciesIds) {
        if (vesselId == null || tripId == null || buyerId == null || sellerId == null
                || speciesIds == null || speciesIds.isEmpty()) {
            throw new BadRequestException("vesselId, tripId, buyerId, sellerId, and at least one speciesId are required");
        }
        Set<UUID> targetSpeciesIds = speciesIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (targetSpeciesIds.isEmpty()) {
            throw new BadRequestException("At least one valid speciesId is required");
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Procurement> records = procurementRepository.findByVesselIdAndTripId(vesselId, tripId, null, buyerId).stream()
                .filter(p -> sellerId.equals(p.getSellerId()) && targetSpeciesIds.contains(p.getSpeciesId()))
                .toList();
        if (records.isEmpty()) {
            throw new ResourceNotFoundException(
                    "No procurement records found for vessel: " + vesselId + ", trip: " + tripId
                            + ", buyer: " + buyerId + ", seller: " + sellerId + ", speciesIds: " + targetSpeciesIds);
        }

        // Reuse existing lotId per species if already generated, otherwise assign LOT-YYYYMMDD-XXXXXXXX
        Map<UUID, String> speciesLotIds = new LinkedHashMap<>();
        for (Procurement record : records) {
            if (record.getLotId() != null && !record.getLotId().isBlank()) {
                speciesLotIds.putIfAbsent(record.getSpeciesId(), record.getLotId());
            }
        }

        String datePart = java.time.format.DateTimeFormatter.BASIC_ISO_DATE.format(now.toLocalDate());

        for (Procurement record : records) {
            String lotId = speciesLotIds.computeIfAbsent(
                    record.getSpeciesId(),
                    k -> "LOT-" + datePart + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT)
            );
            record.setLotId(lotId);
        }

        List<Procurement> saved = procurementRepository.saveAll(records);
        return buildVesselTripResponse(vesselId, tripId, saved, now);
    }

    @Override
    @Transactional(readOnly = true)
    public CatchLotsSummaryResponse getLotsByVesselTripAndBuyer(UUID vesselId, UUID tripId, UUID buyerId) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Procurement> records = procurementRepository.findLotsByVesselIdAndTripIdAndBuyerId(vesselId, tripId, buyerId);

        Map<String, Object> vessel = procurementLookupService != null
                ? procurementLookupService.findVesselById(vesselId) : Map.of();
        Map<String, Object> trip = procurementLookupService != null
                ? procurementLookupService.findTripById(tripId) : Map.of();

        Set<UUID> userIds = new LinkedHashSet<>();
        userIds.add(buyerId);
        Set<UUID> speciesIds = new LinkedHashSet<>();
        Set<UUID> catchIds = new LinkedHashSet<>();
        BigDecimal totalActual = BigDecimal.ZERO;

        for (Procurement p : records) {
            if (p.getSellerId() != null) userIds.add(p.getSellerId());
            if (p.getSpeciesId() != null) speciesIds.add(p.getSpeciesId());
            if (p.getCatchId() != null) catchIds.add(p.getCatchId());
            if (p.getActualWeight() != null) totalActual = totalActual.add(p.getActualWeight());
        }

        Map<UUID, Map<String, Object>> users = procurementLookupService != null
                ? procurementLookupService.findUsersByIds(userIds) : Map.of();
        Map<UUID, String> speciesNames = speciesIds.isEmpty()
                ? Map.of() : speciesLookupService.findSpeciesNamesByIds(speciesIds);
        Map<UUID, Map<String, Object>> catchRecords = new HashMap<>();
        if (!catchIds.isEmpty()) {
            for (CatchRecord cr : catchRepository.findAllById(catchIds)) {
                catchRecords.put(cr.getId(), toCatchMap(cr));
            }
        }

        List<CatchLotItemResponse> lots = mapToCatchLotItems(records, speciesNames, catchRecords, users, now);

        return CatchLotsSummaryResponse.builder()
                .vesselId(vesselId)
                .vessel(vessel)
                .tripId(tripId)
                .trip(trip)
                .buyerId(buyerId)
                .buyer(users.getOrDefault(buyerId, Map.of()))
                .totalLots(lots.size())
                .totalActualWeight(QuantityUtils.qty(totalActual))
                .lots(lots)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AgentDailyLotsResponse getTodayLotsByAgent(UUID agentId, LocalDate date) {
        ZoneId istZone = ZoneId.of("Asia/Kolkata");
        LocalDate targetDate = date != null ? date : LocalDate.now(clock.withZone(istZone));
        OffsetDateTime startOfDay = targetDate.atStartOfDay(istZone).toOffsetDateTime();
        OffsetDateTime endOfDay = targetDate.plusDays(1).atStartOfDay(istZone).toOffsetDateTime();
        OffsetDateTime now = OffsetDateTime.now(clock);

        List<Procurement> records = procurementRepository.findTodayLotsByAgent(agentId, startOfDay, endOfDay);
        return buildAgentLotsResponse(agentId, targetDate, records, now);
    }

    @Override
    @Transactional(readOnly = true)
    public AgentDailyLotsResponse getTodayLotsByExporterAndAgent(UUID exporterId, UUID agentId, LocalDate date) {
        if (exporterId == null) {
            throw new BadRequestException("exporterId is required");
        }
        if (agentId == null) {
            throw new BadRequestException("agentId is required");
        }
        if (procurementLookupService == null || !procurementLookupService.isExporterLinkedToAgent(exporterId, agentId)) {
            throw new BadRequestException("Exporter " + exporterId + " is not linked with Agent " + agentId);
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Procurement> records;
        if (date != null) {
            ZoneId istZone = ZoneId.of("Asia/Kolkata");
            OffsetDateTime startOfDay = date.atStartOfDay(istZone).toOffsetDateTime();
            OffsetDateTime endOfDay = date.plusDays(1).atStartOfDay(istZone).toOffsetDateTime();
            records = procurementRepository.findTodayLotsByAgent(agentId, startOfDay, endOfDay);
        } else {
            records = procurementRepository.findAllLotsByAgent(agentId);
        }
        return buildAgentLotsResponse(agentId, date, records, now);
    }

    private AgentDailyLotsResponse buildAgentLotsResponse(UUID agentId,
                                                        LocalDate responseDate,
                                                        List<Procurement> records,
                                                        OffsetDateTime now) {
        Set<UUID> seedUserIds = new LinkedHashSet<>();
        seedUserIds.add(agentId);
        EnrichedDailyLots enriched = buildEnrichedDailyLots(records, List.of(agentId), seedUserIds, now);

        return AgentDailyLotsResponse.builder()
                .agentId(agentId)
                .agent(enriched.users().getOrDefault(agentId, Map.of()))
                .date(responseDate)
                .totalLots(enriched.lots().size())
                .totalActualWeight(QuantityUtils.qty(enriched.totalActualWeight()))
                .lots(enriched.lots())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ExporterDailyLotsResponse getTodayLotsByExporter(UUID exporterId, LocalDate date) {
        ExporterLotsContext ctx = loadExporterLotsContext(exporterId, date);
        return ExporterDailyLotsResponse.builder()
                .exporterId(exporterId)
                .exporter(ctx.enriched().users().getOrDefault(exporterId, Map.of()))
                .date(date)
                .totalAgents(ctx.agentIds().size())
                .agentIds(ctx.agentIds())
                .agents(ctx.agents())
                .totalLots(ctx.enriched().lots().size())
                .totalActualWeight(QuantityUtils.qty(ctx.enriched().totalActualWeight()))
                .lots(ctx.enriched().lots())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ExporterSegregatedLotsResponse getSegregatedLotsByExporter(UUID exporterId, LocalDate date) {
        ExporterLotsContext ctx = loadExporterLotsContext(exporterId, date);
        List<AgentDailyLotItemResponse> procurementLots = new ArrayList<>();
        List<AgentDailyLotItemResponse> logisticLots = new ArrayList<>();

        for (AgentDailyLotItemResponse item : ctx.enriched().lots()) {
            Logistics logistics = item.getLotId() != null
                    ? ctx.enriched().logisticsByLotId().get(item.getLotId())
                    : null;
            if (logistics == null) {
                procurementLots.add(item.toBuilder().transportationStatus(null).build());
            } else {
                logisticLots.add(item.toBuilder()
                        .procurementId(null)
                        .status(null)
                        .logisticId(logistics.getId())
                        .exporterId(logistics.getExporterId())
                        .exporterName(logistics.getExporterName())
                        .mobileNumber(logistics.getMobileNumber())
                        .vehicleId(logistics.getVehicleId())
                        .registrationNumber(logistics.getRegistrationNumber())
                        .vehicleDetails(logistics.getVehicleDetails())
                        .plantId(logistics.getPlantId())
                        .plantAddress(logistics.getPlantAddress())
                        .logisticsLots(logistics.getLots() == null ? List.of() : logistics.getLots().stream()
                                .filter(Objects::nonNull)
                                .map(LogisticsLotItem::getLotId)
                                .filter(Objects::nonNull)
                                .toList())
                        .assignedAt(logistics.getAssignedAt())
                        .receivedAt(logistics.getReceivedAt())
                        .remarks(logistics.getRemarks())
                        .logisticsCreatedAt(logistics.getCreatedAt())
                        .logisticsUpdatedAt(logistics.getUpdatedAt())
                        .build());
            }
        }

        return ExporterSegregatedLotsResponse.builder()
                .exporterId(exporterId)
                .exporter(ctx.enriched().users().getOrDefault(exporterId, Map.of()))
                .date(date)
                .totalAgents(ctx.agentIds().size())
                .agentIds(ctx.agentIds())
                .agents(ctx.agents())
                .totalLots(ctx.enriched().lots().size())
                .totalProcurementLots(procurementLots.size())
                .totalLogisticLots(logisticLots.size())
                .totalActualWeight(QuantityUtils.qty(ctx.enriched().totalActualWeight()))
                .procurement(procurementLots)
                .logistic(logisticLots)
                .build();
    }

    private ExporterLotsContext loadExporterLotsContext(UUID exporterId, LocalDate date) {
        if (exporterId == null) {
            throw new BadRequestException("exporterId is required");
        }
        OffsetDateTime now = OffsetDateTime.now(clock);

        List<UUID> agentIds = procurementLookupService != null
                ? procurementLookupService.findAgentIdsByExporterId(exporterId)
                : List.of();

        Set<UUID> seedUserIds = new LinkedHashSet<>();
        seedUserIds.add(exporterId);
        seedUserIds.addAll(agentIds);

        List<Procurement> records;
        if (agentIds.isEmpty()) {
            records = List.of();
        } else if (date != null) {
            ZoneId istZone = ZoneId.of("Asia/Kolkata");
            OffsetDateTime startOfDay = date.atStartOfDay(istZone).toOffsetDateTime();
            OffsetDateTime endOfDay = date.plusDays(1).atStartOfDay(istZone).toOffsetDateTime();
            records = procurementRepository.findTodayLotsByAgents(agentIds, startOfDay, endOfDay);
        } else {
            records = procurementRepository.findAllLotsByAgents(agentIds);
        }

        EnrichedDailyLots enriched = buildEnrichedDailyLots(records, agentIds, seedUserIds, now);
        List<Map<String, Object>> agents = agentIds.stream()
                .map(id -> enriched.users().getOrDefault(id, Map.of("id", id)))
                .toList();
        return new ExporterLotsContext(agentIds, agents, enriched);
    }

    private record ExporterLotsContext(
            List<UUID> agentIds,
            List<Map<String, Object>> agents,
            EnrichedDailyLots enriched
    ) {}

    private EnrichedDailyLots buildEnrichedDailyLots(List<Procurement> records,
                                                     Collection<UUID> agentIds,
                                                     Set<UUID> seedUserIds,
                                                     OffsetDateTime now) {
        Set<UUID> vesselIds = new LinkedHashSet<>();
        Set<UUID> tripIds = new LinkedHashSet<>();
        Set<UUID> userIds = new LinkedHashSet<>(seedUserIds);
        Set<UUID> speciesIds = new LinkedHashSet<>();
        Set<UUID> catchIds = new LinkedHashSet<>();
        BigDecimal totalActual = BigDecimal.ZERO;

        for (Procurement p : records) {
            if (p.getVesselId() != null) vesselIds.add(p.getVesselId());
            if (p.getTripId() != null) tripIds.add(p.getTripId());
            if (p.getBuyerId() != null) userIds.add(p.getBuyerId());
            if (p.getSellerId() != null) userIds.add(p.getSellerId());
            if (p.getSpeciesId() != null) speciesIds.add(p.getSpeciesId());
            if (p.getCatchId() != null) catchIds.add(p.getCatchId());
            if (p.getActualWeight() != null) totalActual = totalActual.add(p.getActualWeight());
        }

        Map<UUID, Map<String, Object>> vessels = (procurementLookupService != null && !vesselIds.isEmpty())
                ? procurementLookupService.findVesselsByIds(vesselIds) : Map.of();
        Map<UUID, Map<String, Object>> trips = (procurementLookupService != null && !tripIds.isEmpty())
                ? procurementLookupService.findTripsByIds(tripIds) : Map.of();
        Map<UUID, Map<String, Object>> users = (procurementLookupService != null && !userIds.isEmpty())
                ? procurementLookupService.findUsersByIds(userIds) : Map.of();
        Map<UUID, String> speciesNames = speciesIds.isEmpty()
                ? Map.of() : speciesLookupService.findSpeciesNamesByIds(speciesIds);
        Map<UUID, Map<String, Object>> catchRecords = new HashMap<>();
        if (!catchIds.isEmpty()) {
            for (CatchRecord cr : catchRepository.findAllById(catchIds)) {
                catchRecords.put(cr.getId(), toCatchMap(cr));
            }
        }
        Map<String, Logistics> logisticsByLotId = resolveLatestLogisticsByLotId(agentIds, records);
        Map<String, String> transportationStatusByLotId = new HashMap<>();
        logisticsByLotId.forEach((lotId, l) -> {
            if (l.getStatus() != null) {
                transportationStatusByLotId.put(lotId, l.getStatus().name());
            }
        });

        List<AgentDailyLotItemResponse> lots = records.stream().map(p -> {
            boolean isLocked = ProcurementStatus.isReservedStatus(p.getStatus())
                    && p.getLockedUntil() != null
                    && p.getLockedUntil().isAfter(now);
            return AgentDailyLotItemResponse.builder()
                    .procurementId(p.getId())
                    .lotId(p.getLotId())
                    .agentId(p.getBuyerId())
                    .agent(safeMapGet(users, p.getBuyerId()))
                    .vesselId(p.getVesselId())
                    .vessel(safeMapGet(vessels, p.getVesselId()))
                    .tripId(p.getTripId())
                    .trip(safeMapGet(trips, p.getTripId()))
                    .speciesId(p.getSpeciesId())
                    .speciesName(p.getSpeciesId() != null ? speciesNames.get(p.getSpeciesId()) : null)
                    .catchId(p.getCatchId())
                    .catchRecord(safeMapGet(catchRecords, p.getCatchId()))
                    .sellerId(p.getSellerId())
                    .seller(safeMapGet(users, p.getSellerId()))
                    .captainId(p.getCaptainId())
                    .approvedBy(p.getApprovedBy())
                    .estimatedWeightByCaptain(p.getEstimatedWeightByCaptain())
                    .actualWeight(p.getActualWeight())
                    .variance(p.getVariance())
                    .availableQuantity(p.getAvailableQuantity())
                    .reasons(p.getReasons() == null ? List.of() : new ArrayList<>(p.getReasons()))
                    .comment(p.getComment())
                    .status(p.getStatus())
                    .transportationStatus(transportationStatusByLotId.getOrDefault(p.getLotId(), "NOT_ASSIGNED"))
                    .locked(isLocked)
                    .confirmedAt(p.getConfirmedAt())
                    .createdAt(p.getCreatedAt())
                    .updatedAt(p.getUpdatedAt())
                    .build();
        }).toList();

        return new EnrichedDailyLots(users, lots, totalActual, logisticsByLotId);
    }

    private record EnrichedDailyLots(
            Map<UUID, Map<String, Object>> users,
            List<AgentDailyLotItemResponse> lots,
            BigDecimal totalActualWeight,
            Map<String, Logistics> logisticsByLotId
    ) {}

    private static Map<String, Object> safeMapGet(Map<UUID, Map<String, Object>> map, UUID key) {
        if (map == null || key == null) {
            return Map.of();
        }
        return map.getOrDefault(key, Map.of());
    }

    private Map<String, Logistics> resolveLatestLogisticsByLotId(Collection<UUID> agentIds, List<Procurement> records) {
        if (logisticsRepository == null || agentIds == null || agentIds.isEmpty() || records == null || records.isEmpty()) {
            return Map.of();
        }
        Set<String> lotIds = new LinkedHashSet<>();
        for (Procurement p : records) {
            if (p.getLotId() != null && !p.getLotId().isBlank()) {
                lotIds.add(p.getLotId().trim());
            }
        }
        if (lotIds.isEmpty()) {
            return Map.of();
        }
        String lotIdsCsv = String.join(",", lotIds);
        List<Logistics> logisticsList = logisticsRepository.findLatestByAgentIdsAndLotIds(agentIds, lotIdsCsv);
        if (logisticsList == null || logisticsList.isEmpty()) {
            return Map.of();
        }
        Map<String, Logistics> logisticsByLot = new HashMap<>();
        // Ordered newest-first; putIfAbsent retains the latest logistics record for each lotId.
        for (Logistics logistics : logisticsList) {
            if (logistics.getLots() == null || logistics.getStatus() == null) {
                continue;
            }
            for (LogisticsLotItem item : logistics.getLots()) {
                String lotId = item != null ? item.getLotId() : null;
                if (lotId != null && lotIds.contains(lotId)) {
                    logisticsByLot.putIfAbsent(lotId, logistics);
                }
            }
        }
        return logisticsByLot;
    }

    @Override
    @Transactional(readOnly = true)
    public LotDetailsResponse getByLotId(String lotId) {
        if (lotId == null || lotId.isBlank()) {
            throw new BadRequestException("lotId is required");
        }
        String normalizedLotId = lotId.trim();
        List<Procurement> records = procurementRepository.findByLotId(normalizedLotId);
        if (records.isEmpty()) {
            throw new ResourceNotFoundException("Procurement lot not found with lotId: " + normalizedLotId);
        }

        return buildLotDetailsResponse(records, OffsetDateTime.now(clock));
    }

    private LotDetailsResponse buildLotDetailsResponse(List<Procurement> records, OffsetDateTime now) {
        Procurement primary = records.get(0);
        UUID vesselId = primary.getVesselId();
        UUID tripId = primary.getTripId();
        UUID buyerId = primary.getBuyerId();
        UUID sellerId = primary.getSellerId();
        UUID speciesId = primary.getSpeciesId();

        Map<String, Object> vessel = procurementLookupService != null
                ? procurementLookupService.findVesselById(vesselId) : Map.of();
        Map<String, Object> trip = procurementLookupService != null
                ? procurementLookupService.findTripById(tripId) : Map.of();

        Set<UUID> userIds = new LinkedHashSet<>();
        Set<UUID> speciesIds = new LinkedHashSet<>();
        Set<UUID> catchIds = new LinkedHashSet<>();
        BigDecimal totalEstimated = BigDecimal.ZERO;
        BigDecimal totalActual = BigDecimal.ZERO;
        BigDecimal totalVariance = BigDecimal.ZERO;
        BigDecimal totalAvailable = BigDecimal.ZERO;

        for (Procurement p : records) {
            if (p.getBuyerId() != null) userIds.add(p.getBuyerId());
            if (p.getSellerId() != null) userIds.add(p.getSellerId());
            if (p.getCaptainId() != null) userIds.add(p.getCaptainId());
            if (p.getSpeciesId() != null) speciesIds.add(p.getSpeciesId());
            if (p.getCatchId() != null) catchIds.add(p.getCatchId());
            if (p.getEstimatedWeightByCaptain() != null) totalEstimated = totalEstimated.add(p.getEstimatedWeightByCaptain());
            if (p.getActualWeight() != null) totalActual = totalActual.add(p.getActualWeight());
            if (p.getVariance() != null) totalVariance = totalVariance.add(p.getVariance());
            if (p.getAvailableQuantity() != null) totalAvailable = totalAvailable.add(p.getAvailableQuantity());
        }

        UUID captainId = records.stream()
                .map(Procurement::getCaptainId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        UUID approvedBy = records.stream()
                .map(Procurement::getApprovedBy)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);

        Map<UUID, Map<String, Object>> users = procurementLookupService != null
                ? procurementLookupService.findUsersByIds(userIds) : Map.of();
        Map<UUID, Map<String, Object>> speciesDetailsById = procurementLookupService != null
                ? procurementLookupService.findSpeciesByIds(speciesIds) : Map.of();
        Map<UUID, String> speciesNames = new HashMap<>(speciesIds.isEmpty()
                ? Map.of() : speciesLookupService.findSpeciesNamesByIds(speciesIds));
        for (Map.Entry<UUID, Map<String, Object>> entry : speciesDetailsById.entrySet()) {
            Object resolvedName = entry.getValue().get("speciesName");
            if (resolvedName instanceof String name && !name.isBlank()) {
                speciesNames.putIfAbsent(entry.getKey(), name);
            }
        }

        Map<UUID, Map<String, Object>> catchRecords = new HashMap<>();
        if (!catchIds.isEmpty()) {
            for (CatchRecord cr : catchRepository.findAllById(catchIds)) {
                catchRecords.put(cr.getId(), toCatchMap(cr));
            }
        }

        List<CatchLotItemResponse> items = mapToCatchLotItems(records, speciesNames, catchRecords, users, now);
        Map<String, Object> primarySpecies = speciesDetailsById.getOrDefault(speciesId, Map.of());
        String vesselName = vessel.get("name") instanceof String s ? s : null;
        String tripNo = trip.get("tripNo") instanceof String s ? s : null;

        return LotDetailsResponse.builder()
                .lotId(primary.getLotId())
                .vesselId(vesselId)
                .vesselName(vesselName)
                .vessel(vessel)
                .tripId(tripId)
                .tripNo(tripNo)
                .trip(trip)
                .buyerId(buyerId)
                .buyer(users.getOrDefault(buyerId, Map.of()))
                .sellerId(sellerId)
                .seller(users.getOrDefault(sellerId, Map.of()))
                .captainId(captainId)
                .captain(captainId != null ? users.getOrDefault(captainId, Map.of()) : Map.of())
                .approvedBy(approvedBy)
                .speciesId(speciesId)
                .speciesName(speciesNames.get(speciesId))
                .species(primarySpecies)
                .totalRecords(items.size())
                .totalEstimatedWeight(QuantityUtils.qty(totalEstimated))
                .totalActualWeight(QuantityUtils.qty(totalActual))
                .totalVariance(QuantityUtils.qty(totalVariance))
                .totalAvailableQuantity(QuantityUtils.qty(totalAvailable))
                .procurements(items)
                .build();
    }

    private List<CatchLotItemResponse> mapToCatchLotItems(List<Procurement> records,
                                                            Map<UUID, String> speciesNames,
                                                            Map<UUID, Map<String, Object>> catchRecords,
                                                            Map<UUID, Map<String, Object>> users,
                                                            OffsetDateTime now) {
        return records.stream().map(p -> {
            boolean isLocked = ProcurementStatus.isReservedStatus(p.getStatus())
                    && p.getLockedUntil() != null
                    && p.getLockedUntil().isAfter(now);
            return CatchLotItemResponse.builder()
                    .procurementId(p.getId())
                    .lotId(p.getLotId())
                    .speciesId(p.getSpeciesId())
                    .speciesName(speciesNames.get(p.getSpeciesId()))
                    .catchId(p.getCatchId())
                    .catchRecord(catchRecords.getOrDefault(p.getCatchId(), Map.of()))
                    .sellerId(p.getSellerId())
                    .seller(users.getOrDefault(p.getSellerId(), Map.of()))
                    .captainId(p.getCaptainId())
                    .captain(p.getCaptainId() != null ? users.getOrDefault(p.getCaptainId(), Map.of()) : Map.of())
                    .approvedBy(p.getApprovedBy())
                    .estimatedWeightByCaptain(p.getEstimatedWeightByCaptain())
                    .actualWeight(p.getActualWeight())
                    .variance(p.getVariance())
                    .availableQuantity(p.getAvailableQuantity())
                    .reasons(p.getReasons() == null ? List.of() : new ArrayList<>(p.getReasons()))
                    .comment(p.getComment())
                    .status(p.getStatus())
                    .locked(isLocked)
                    .confirmedAt(p.getConfirmedAt())
                    .createdAt(p.getCreatedAt())
                    .updatedAt(p.getUpdatedAt())
                    .build();
        }).toList();
    }

    private static Map<String, Object> toCatchMap(CatchRecord cr) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("catchId", cr.getId());
        if (cr.getCatchNo() != null) map.put("catchNo", cr.getCatchNo());
        if (cr.getTripId() != null) map.put("tripId", cr.getTripId());
        if (cr.getHaulId() != null) map.put("haulId", cr.getHaulId());
        if (cr.getSpeciesId() != null) map.put("speciesId", cr.getSpeciesId());
        if (cr.getQuantity() != null) map.put("quantity", cr.getQuantity());
        if (cr.getUnit() != null) map.put("unit", cr.getUnit());
        if (cr.getFishingAreaCode() != null) map.put("fishingAreaCode", cr.getFishingAreaCode());
        if (cr.getCaughtAt() != null) map.put("caughtAt", cr.getCaughtAt().toString());
        if (cr.getStatus() != null) map.put("status", cr.getStatus().name());
        return map;
    }

    private VesselTripProcurementsResponse buildVesselTripResponse(UUID vesselId,
                                                                   UUID tripId,
                                                                   List<Procurement> records,
                                                                   OffsetDateTime now) {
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

        if (ProcurementStatus.isReservedStatus(entity.getStatus())
                && entity.getLockedUntil() != null
                && !entity.getLockedUntil().isAfter(now)) {
            archiveAndDeleteCancelledProcurements(List.of(entity), EXPIRED_LOCK_REASON, null, null, now);
            RollbackSnapshot rolledBack = resolveRollbackSnapshot(entity);

            ProcurementResponse cancelledView = procurementMapper.toResponse(entity, now);
            cancelledView.setStatus(ProcurementStatus.CANCELLED.name());
            cancelledView.setLocked(false);
            cancelledView.setLockedAt(null);
            cancelledView.setLockedUntil(null);
            cancelledView.setEstimatedWeightByCaptain(rolledBack.estimatedWeightByCaptain());
            cancelledView.setActualWeight(rolledBack.actualWeight());
            cancelledView.setVariance(rolledBack.variance());
            cancelledView.setAvailableQuantity(rolledBack.availableQuantity());
            return enrichSpeciesName(cancelledView);
        }

        return enrichSpeciesName(procurementMapper.toResponse(entity, now));
    }

    @Override
    @Transactional
    public CancelProcurementResponse cancelProcurement(UUID procurementId, CancelProcurementRequest request) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        Procurement entity = procurementRepository.findById(procurementId)
                .orElseThrow(() -> {
                    if (procurementCancellationRepository.existsByProcurementId(procurementId)) {
                        return new ConflictException("Procurement " + procurementId + " is already cancelled");
                    }
                    return ResourceNotFoundException.of("Procurement", procurementId);
                });

        if (ProcurementStatus.isConfirmedStatus(entity.getStatus())) {
            throw new ConflictException("Cannot cancel procurement " + procurementId
                    + " because it is already " + entity.getStatus());
        }

        // Lock catch row when present so rollback and subsequent reservations serialize cleanly
        catchRepository.findByIdForUpdate(entity.getCatchId());

        String reason = request.getCancelledReason().trim();
        List<String> cancellationReasons = resolveCancellationReasons(entity, request.getReasons());
        UUID canceledBy = SecurityUtils.getCurrentUserId().orElse(null);
        archiveAndDeleteCancelledProcurements(List.of(entity), reason, cancellationReasons, canceledBy, now);

        return buildCancelProcurementResponse(entity, reason, cancellationReasons, canceledBy, now);
    }

    @Override
    @Transactional
    public List<CancelProcurementResponse> cancelProcurements(List<UUID> procurementIds, String cancelledReason) {
        if (procurementIds == null || procurementIds.isEmpty()) {
            throw new BadRequestException("At least one procurementId is required");
        }
        if (cancelledReason == null || cancelledReason.isBlank()) {
            throw new BadRequestException("cancelledReason is required");
        }
        String reason = cancelledReason.trim();
        if (reason.length() > 1000) {
            throw new BadRequestException("cancelledReason must not exceed 1000 characters");
        }

        Set<UUID> ids = new LinkedHashSet<>();
        for (UUID id : procurementIds) {
            if (id == null) {
                throw new BadRequestException("procurementIds must not contain null values");
            }
            ids.add(id);
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        Map<UUID, Procurement> byId = new LinkedHashMap<>();
        for (Procurement p : procurementRepository.findAllById(ids)) {
            byId.put(p.getId(), p);
        }

        List<Procurement> entities = new ArrayList<>(ids.size());
        Set<UUID> catchIds = new TreeSet<>();
        for (UUID id : ids) {
            Procurement entity = byId.get(id);
            if (entity == null) {
                if (procurementCancellationRepository.existsByProcurementId(id)) {
                    throw new ConflictException("Procurement " + id + " is already cancelled");
                }
                throw ResourceNotFoundException.of("Procurement", id);
            }
            if (ProcurementStatus.isConfirmedStatus(entity.getStatus())) {
                throw new ConflictException("Cannot cancel procurement " + id
                        + " because it is already " + entity.getStatus());
            }
            if (entity.getCatchId() != null) {
                catchIds.add(entity.getCatchId());
            }
            entities.add(entity);
        }

        // Acquire catch locks in deterministic order before archiving and rolling back
        for (UUID catchId : catchIds) {
            catchRepository.findByIdForUpdate(catchId);
        }

        UUID canceledBy = SecurityUtils.getCurrentUserId().orElse(null);
        archiveAndDeleteCancelledProcurements(entities, reason, null, canceledBy, now);

        List<CancelProcurementResponse> responses = new ArrayList<>(entities.size());
        for (Procurement entity : entities) {
            List<String> cancellationReasons = resolveCancellationReasons(entity, null);
            responses.add(buildCancelProcurementResponse(entity, reason, cancellationReasons, canceledBy, now));
        }
        return responses;
    }

    private CancelProcurementResponse buildCancelProcurementResponse(Procurement entity,
                                                                     String reason,
                                                                     List<String> cancellationReasons,
                                                                     UUID canceledBy,
                                                                     OffsetDateTime now) {
        RollbackSnapshot rolledBack = resolveRollbackSnapshot(entity);
        return CancelProcurementResponse.builder()
                .procurementId(entity.getId())
                .status(ProcurementStatus.CANCELLED.name())
                .cancelledReason(reason)
                .reasons(cancellationReasons)
                .cancelledAt(now)
                .catchId(entity.getCatchId())
                .vesselId(entity.getVesselId())
                .tripId(entity.getTripId())
                .captainId(entity.getCaptainId())
                .canceledBy(canceledBy)
                .previousProcurementId(rolledBack.previousProcurementId())
                .estimatedWeightByCaptain(rolledBack.estimatedWeightByCaptain())
                .actualWeight(rolledBack.actualWeight())
                .variance(rolledBack.variance())
                .availableQuantity(rolledBack.availableQuantity())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProcurementCancellationResponse> getCancellations(UUID procurementId) {
        if (procurementId != null) {
            return procurementCancellationRepository.findByProcurementId(procurementId)
                    .map(procurementMapper::toCancellationResponse)
                    .map(List::of)
                    .orElseGet(List::of);
        }
        return procurementCancellationRepository.findAllByOrderByCancelledAtDesc().stream()
                .map(procurementMapper::toCancellationResponse)
                .toList();
    }

    @Override
    @Scheduled(
            fixedDelayString = "${procurement.lock-cleanup-ms:60000}",
            initialDelayString = "${procurement.lock-cleanup-initial-delay-ms:60000}"
    )
    @Transactional
    public int releaseExpiredLocks() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Procurement> expired = procurementRepository.findAllExpiredReservations(now);
        int released = archiveAndDeleteCancelledProcurements(expired, EXPIRED_LOCK_REASON, null, null, now);
        if (released > 0) {
            log.info("Rolled back and archived {} expired procurement reservation lock(s) at {}", released, now);
        }
        return released;
    }

    private String resolveTargetStatus(String requestedStatus) {
        Optional<String> jwtRole = SecurityUtils.getCurrentJwtRole();
        if (ProcurementStatus.isReservedStatus(requestedStatus)) {
            return jwtRole.map(ProcurementStatus::reservedStatusForRole).orElse(requestedStatus);
        }
        return jwtRole.map(ProcurementStatus::confirmedStatusForRole).orElse(requestedStatus);
    }

    private int archiveAndDeleteCancelledProcurements(List<Procurement> toCancel,
                                                       String reason,
                                                       List<String> overrideReasons,
                                                       UUID canceledBy,
                                                       OffsetDateTime now) {
        if (toCancel == null || toCancel.isEmpty()) {
            return 0;
        }
        List<ProcurementCancellation> cancellations = new ArrayList<>();
        for (Procurement procurement : toCancel) {
            if (!procurementCancellationRepository.existsByProcurementId(procurement.getId())) {
                ProcurementCancellation cancellation = new ProcurementCancellation();
                cancellation.setProcurementId(procurement.getId());
                cancellation.setBuyerId(procurement.getBuyerId());
                cancellation.setSellerId(procurement.getSellerId());
                cancellation.setCaptainId(procurement.getCaptainId());
                cancellation.setCanceledBy(canceledBy);
                cancellation.setSpeciesId(procurement.getSpeciesId());
                cancellation.setVesselId(procurement.getVesselId());
                cancellation.setTripId(procurement.getTripId());
                cancellation.setCatchId(procurement.getCatchId());
                cancellation.setEstimatedWeightByCaptain(procurement.getEstimatedWeightByCaptain());
                cancellation.setActualWeight(procurement.getActualWeight());
                cancellation.setVariance(procurement.getVariance());
                cancellation.setAvailableQuantity(procurement.getAvailableQuantity());
                cancellation.setReasons(resolveCancellationReasons(procurement, overrideReasons));
                cancellation.setComment(procurement.getComment());
                cancellation.setStatus(ProcurementStatus.CANCELLED.name());
                cancellation.setCancelledReason(reason);
                cancellation.setLockedAt(procurement.getLockedAt());
                cancellation.setLockedUntil(procurement.getLockedUntil());
                cancellation.setConfirmedAt(procurement.getConfirmedAt());
                cancellation.setCancelledAt(now);
                cancellation.setCreatedAt(procurement.getCreatedAt() != null ? procurement.getCreatedAt() : now);
                cancellation.setUpdatedAt(now);
                cancellations.add(cancellation);
            }
        }
        if (!cancellations.isEmpty()) {
            procurementCancellationRepository.saveAll(cancellations);
        }
        procurementRepository.deleteAllInBatch(toCancel);
        procurementRepository.flush();
        return toCancel.size();
    }

    private List<String> resolveCancellationReasons(Procurement procurement, List<String> overrideReasons) {
        List<String> normalizedOverride = normalizeReasons(overrideReasons);
        if (!normalizedOverride.isEmpty()) {
            return normalizedOverride;
        }
        return normalizeReasons(procurement.getReasons());
    }

    private RollbackSnapshot resolveRollbackSnapshot(Procurement cancelledEntity) {
        Optional<Procurement> previousConfirmed = procurementRepository
                .findConfirmedByCatchIdOrderByConfirmedAtDesc(cancelledEntity.getCatchId())
                .stream()
                .findFirst();

        BigDecimal confirmedTotal = procurementRepository.sumConfirmedWeightByCatchId(cancelledEntity.getCatchId());
        if (confirmedTotal == null) {
            confirmedTotal = BigDecimal.ZERO;
        }

        BigDecimal estimated = QuantityUtils.qty(previousConfirmed
                .map(Procurement::getEstimatedWeightByCaptain)
                .orElse(cancelledEntity.getEstimatedWeightByCaptain()));
        BigDecimal actual = QuantityUtils.qty(previousConfirmed
                .map(Procurement::getActualWeight)
                .orElse(BigDecimal.ZERO));
        BigDecimal variance = QuantityUtils.qty(previousConfirmed
                .map(Procurement::getVariance)
                .orElse(BigDecimal.ZERO));
        BigDecimal available = QuantityUtils.qty(previousConfirmed
                .map(Procurement::getAvailableQuantity)
                .orElse(estimated.subtract(confirmedTotal).max(BigDecimal.ZERO)));

        return new RollbackSnapshot(
                previousConfirmed.map(Procurement::getId).orElse(null),
                estimated,
                actual,
                variance,
                available
        );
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

    private static List<String> normalizeReasons(List<String> reasons) {
        if (reasons == null || reasons.isEmpty()) {
            return new ArrayList<>();
        }
        return reasons.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private record RollbackSnapshot(
            UUID previousProcurementId,
            BigDecimal estimatedWeightByCaptain,
            BigDecimal actualWeight,
            BigDecimal variance,
            BigDecimal availableQuantity
    ) {}

    private static String extractUserEmail(Map<String, Object> primaryUser, Map<String, Object> fallbackUser) {
        if (primaryUser != null && primaryUser.get("email") instanceof String e && !e.isBlank()) {
            return e.trim();
        }
        if (fallbackUser != null && fallbackUser.get("email") instanceof String e2 && !e2.isBlank()) {
            return e2.trim();
        }
        return null;
    }

    private record ApprovalLotKey(UUID sellerId, UUID captainId, String lotKey) {}
}
