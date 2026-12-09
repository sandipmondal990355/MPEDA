//package com.mpeda.app.sevice.impl;
//
//import com.mpeda.app.dto.*;
//import com.mpeda.app.entity.CatchRecord;
//import com.mpeda.app.enums.CatchStatus;
//import com.mpeda.app.enums.SyncStatus;
//import com.mpeda.app.exception.BadRequestException;
//import com.mpeda.app.exception.ConflictException;
//import com.mpeda.app.exception.ResourceNotFoundException;
//import com.mpeda.app.mapper.CatchMapper;
//import com.mpeda.app.repository.CatchRecordRepository;
//import com.mpeda.app.sevice.CatchService;
//import com.mpeda.app.utils.PageUtils;
//import lombok.RequiredArgsConstructor;
//import org.springframework.data.domain.Pageable;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.time.LocalDate;
//import java.time.format.DateTimeFormatter;
//import java.util.*;
//import java.util.function.Function;
//import java.util.stream.Collectors;
//
//@Service
//@RequiredArgsConstructor
//public class CatchServiceImpl implements CatchService {
//
//    private final CatchRecordRepository catchRepository;
//    private final CatchMapper catchMapper;
//
//    @Override
//    @Transactional
//    public List<CatchResponse> createCatch(CreateCatchRequest request) {
//        return createRows(request).rows().stream().map(catchMapper::toResponse).toList();
//    }
//
////    private CreateOutcome createRows(CreateCatchRequest request) {
////        validateNoDuplicateSpecies(request.getItems());
////
////        // Phase 1: find rows that already exist and detect key reuse, before saving anything.
////        Map<UUID, CatchRecord> existingBySpecies = new HashMap<>();
////        for (CatchItemRequest item : request.getItems()) {
////            String key = buildClientTxId(request.getClientTransactionId(), item.getSpeciesId());
////            if (key == null) continue;
////            var existing = catchRepository.findByClientTransactionId(key);
////            if (existing.isPresent()) {
////                if (!existing.get().getTripId().equals(request.getTripId())) {
////                    throw new ConflictException("clientTransactionId '" + request.getClientTransactionId()
////                            + "' already used for a different trip");
////                }
////                existingBySpecies.put(item.getSpeciesId(), existing.get());
////            }
////        }
////
////        // Phase 2: reuse existing rows, create the rest.
////        List<CatchRecord> rows = new ArrayList<>();
////        int created = 0;
////        for (CatchItemRequest item : request.getItems()) {
////            CatchRecord existing = existingBySpecies.get(item.getSpeciesId());
////            if (existing != null) {
////                rows.add(existing);
////                continue;
////            }
////            CatchRecord catchRecord = catchMapper.toEntity(request, item,
////                    buildClientTxId(request.getClientTransactionId(), item.getSpeciesId()));
////            catchRecord.setCatchNo(generateCatchNo());
////            catchRecord.setStatus(CatchStatus.DRAFT);
////            catchRecord.addLocation(catchMapper.toLocation(request));
////            rows.add(catchRepository.save(catchRecord));
////            created++;
////        }
////        return new CreateOutcome(rows, created);
////    }
////
////    private record CreateOutcome(List<CatchRecord> rows, int created) {}
////
////    private void validateNoDuplicateSpecies(List<CatchItemRequest> items) {
////        Set<UUID> seen = new HashSet<>();
////        for (CatchItemRequest item : items) {
////            if (!seen.add(item.getSpeciesId())) {
////                throw new BadRequestException("Species appears more than once in the request: " + item.getSpeciesId());
////            }
////        }
////    }
////
////    /** Per-species key = request key + ":" + speciesId; null when the client sent no key. */
////    private String buildClientTxId(String requestKey, UUID speciesId) {
////        if (requestKey == null || requestKey.isBlank()) {
////            return null;
////        }
////        return requestKey.trim() + ":" + speciesId;
////    }
//
//    private record ItemKey(UUID speciesId, UUID haulId) {}
//
//    private static ItemKey keyOf(CatchItemRequest item) {
//        return new ItemKey(item.getSpeciesId(), item.getHaulId());
//    }
//
//    private CreateOutcome createRows(CreateCatchRequest request) {
//        validateNoDuplicateItems(request.getItems());
//
//        Map<ItemKey, CatchRecord> existingByItem = new HashMap<>();
//        for (CatchItemRequest item : request.getItems()) {
//            String key = buildClientTxId(request.getClientTransactionId(), item);
//            if (key == null) continue;
//            var existing = catchRepository.findByClientTransactionId(key);
//            if (existing.isPresent()) {
//                if (!existing.get().getTripId().equals(request.getTripId())) {
//                    throw new ConflictException("clientTransactionId '" + request.getClientTransactionId()
//                            + "' already used for a different trip");
//                }
//                existingByItem.put(keyOf(item), existing.get());
//            }
//        }
//
//        List<CatchRecord> rows = new ArrayList<>();
//        int created = 0;
//        for (CatchItemRequest item : request.getItems()) {
//            CatchRecord existing = existingByItem.get(keyOf(item));
//            if (existing != null) {
//                rows.add(existing);
//                continue;
//            }
//            CatchRecord catchRecord = catchMapper.toEntity(request, item,
//                    buildClientTxId(request.getClientTransactionId(), item));
//            catchRecord.setCatchNo(generateCatchNo());
//            catchRecord.setStatus(CatchStatus.DRAFT);
//            catchRecord.addLocation(catchMapper.toLocation(item));
//            rows.add(catchRepository.save(catchRecord));
//            created++;
//        }
//        return new CreateOutcome(rows, created);
//    }
//
//    private void validateNoDuplicateItems(List<CatchItemRequest> items) {
//        Set<ItemKey> seen = new HashSet<>();
//        for (CatchItemRequest item : items) {
//            if (!seen.add(keyOf(item))) {
//                throw new BadRequestException("Species " + item.getSpeciesId()
//                        + " appears more than once for haul " + item.getHaulId());
//            }
//        }
//    }
//
//    /** Per-item key = request key + ":" + speciesId + ":" + haulId (or "-"); null when no key was sent. */
//    private String buildClientTxId(String requestKey, CatchItemRequest item) {
//        if (requestKey == null || requestKey.isBlank()) {
//            return null;
//        }
//        return requestKey.trim() + ":" + item.getSpeciesId() + ":"
//                + (item.getHaulId() == null ? "-" : item.getHaulId());
//    }
//
//    @Override
//    @Transactional(readOnly = true)
//    public CatchResponse getCatch(UUID catchId) {
//        return catchMapper.toResponse(load(catchId));
//    }
//
//    @Override
//    @Transactional(readOnly = true)
//    public PageResponse<CatchResponse> searchCatches(UUID tripId, UUID haulId,
//                                                     CatchStatus status, Pageable pageable) {
//        return PageResponse.from(
//                catchRepository.search(tripId, haulId, status, PageUtils.cap(pageable)),
//                catchMapper::toSummary);
//    }
//
////    @Override
////    @Transactional
////    public CatchResponse submitCatch(UUID catchId) {
////        CatchRecord catchRecord = load(catchId);
////
////        if (catchRecord.getStatus() == CatchStatus.SUBMITTED) {
////            return catchMapper.toResponse(catchRecord);              // idempotent replay
////        }
////        if (catchRecord.getStatus() != CatchStatus.DRAFT) {
////            throw new ConflictException(
////                    "Only DRAFT catches can be submitted, current: " + catchRecord.getStatus());
////        }
////
////        catchRecord.setStatus(CatchStatus.SUBMITTED);
////        return catchMapper.toResponse(catchRepository.save(catchRecord));
////    }
//
//    // ---- helpers ----
//
//    private CatchRecord load(UUID catchId) {
//        return catchRepository.findById(catchId)
//                .orElseThrow(() -> ResourceNotFoundException.of("Catch", catchId));
//    }
//
//    private static String generateCatchNo() {
//        return "CAT-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
//                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
//    }
//
////    @Override
////    @Transactional
////    public CatchResponse updateCatch(UUID catchId, UpdateCatchRequest request) {
////        validateUpdateRequest(request);
////        CatchRecord catchRecord = load(catchId);
////        applyDraftUpdate(catchRecord, request);
////        return catchMapper.toResponse(catchRepository.save(catchRecord));
////    }
//
////    private void validateUpdateRequest(UpdateCatchRequest request) {
////        boolean nothingToUpdate = request.getSpeciesId() == null
////                && request.getQuantity() == null
////                && request.getUnit() == null
////                && request.getFishingAreaCode() == null
////                && request.getCaughtAt() == null
////                && request.getLatitude() == null
////                && request.getLongitude() == null;
////        if (nothingToUpdate) {
////            throw new BadRequestException("At least one field is required to update");
////        }
////        if ((request.getLatitude() == null) != (request.getLongitude() == null)) {
////            throw new BadRequestException("latitude and longitude must be provided together");
////        }
////    }
//
////    private void applyDraftUpdate(CatchRecord catchRecord, UpdateCatchRequest request) {
////        if (catchRecord.getStatus() != CatchStatus.DRAFT) {
////            throw new ConflictException("Only DRAFT catches can be updated, current: "
////                    + catchRecord.getStatus() + " (catch " + catchRecord.getId() + ")");
////        }
////        catchMapper.applyUpdate(catchRecord, request);
////    }
//
//    @Override
//    @Transactional
//    public List<CatchResponse> updateCatches(List<UpdateCatchRequest> requests) {
//        if (requests == null || requests.isEmpty()) {
//            throw new BadRequestException("At least one catch is required");
//        }
//
//        // Validate everything first so nothing changes if any item is bad.
//        Set<UUID> ids = new LinkedHashSet<>();
//        for (UpdateCatchRequest request : requests) {
//            if (request.getCatchId() == null) {
//                throw new BadRequestException("catchId is required for every item");
//            }
//            if (!ids.add(request.getCatchId())) {
//                throw new BadRequestException("catchId appears more than once: " + request.getCatchId());
//            }
//            validateUpdateRequest(request);
//        }
//
//        Map<UUID, CatchRecord> byId = loadAll(ids);
//
//        List<CatchResponse> responses = new ArrayList<>();
//        for (UpdateCatchRequest request : requests) {
//            CatchRecord catchRecord = byId.get(request.getCatchId());
//            if (catchRecord.getStatus() != CatchStatus.DRAFT) {
//                throw new ConflictException("Only DRAFT catches can be updated, current: "
//                        + catchRecord.getStatus() + " (catch " + catchRecord.getId() + ")");
//            }
//            catchMapper.applyUpdate(catchRecord, request);
//            responses.add(catchMapper.toResponse(catchRepository.save(catchRecord)));
//        }
//        return responses;
//    }
//
//    @Override
//    @Transactional
//    public List<CatchResponse> submitCatches(List<UUID> catchIds) {
//        if (catchIds == null || catchIds.isEmpty()) {
//            throw new BadRequestException("At least one catchId is required");
//        }
//
//        Set<UUID> ids = new LinkedHashSet<>(catchIds);          // duplicate ids are ignored
//        Map<UUID, CatchRecord> byId = loadAll(ids);
//
//        // Validate all rows first, then change them.
//        for (UUID id : ids) {
//            CatchStatus current = byId.get(id).getStatus();
//            if (current != CatchStatus.DRAFT && current != CatchStatus.SUBMITTED) {
//                throw new ConflictException("Catch " + id + " cannot be submitted, current: " + current);
//            }
//        }
//
//        List<CatchResponse> responses = new ArrayList<>();
//        for (UUID id : ids) {
//            CatchRecord catchRecord = byId.get(id);
//            if (catchRecord.getStatus() == CatchStatus.DRAFT) {
//                catchRecord.setStatus(CatchStatus.SUBMITTED);
//                catchRecord = catchRepository.save(catchRecord);
//            }
//            responses.add(catchMapper.toResponse(catchRecord));  // already SUBMITTED = idempotent
//        }
//        return responses;
//    }
//
//// ---- helpers ----
//
//    private void validateUpdateRequest(UpdateCatchRequest request) {
//        boolean nothingToUpdate = request.getSpeciesId() == null
//                && request.getHaulId() == null
//                && request.getQuantity() == null
//                && request.getUnit() == null
//                && request.getTotalBox() == null
//                && request.getEstimatedBoxWeight() == null
//                && request.getPresentation() == null
//                && request.getFishingAreaCode() == null
//                && request.getCatchDate() == null
//                && request.getCaughtAt() == null
//                && request.getFishingGear() == null
//                && request.getLatitude() == null
//                && request.getLongitude() == null;
//        if (nothingToUpdate) {
//            throw new BadRequestException("Nothing to update for catch " + request.getCatchId());
//        }
//        if ((request.getLatitude() == null) != (request.getLongitude() == null)) {
//            throw new BadRequestException(
//                    "latitude and longitude must be provided together (catch " + request.getCatchId() + ")");
//        }
//    }
//
//    /** Loads all ids or throws 404 listing the missing ones. */
//    private Map<UUID, CatchRecord> loadAll(Set<UUID> ids) {
//        Map<UUID, CatchRecord> byId = catchRepository.findAllById(ids).stream()
//                .collect(Collectors.toMap(CatchRecord::getId, Function.identity()));
//        List<UUID> missing = ids.stream().filter(id -> !byId.containsKey(id)).toList();
//        if (!missing.isEmpty()) {
//            throw new ResourceNotFoundException("Catch not found: " + missing);
//        }
//        return byId;
//    }
//
//    @Override
//    @Transactional
//    public SyncResponse synchronize(OfflineSyncRequest request) {
//        List<SyncRecordResult> results = new ArrayList<>();
//        int applied = 0, duplicates = 0, rejected = 0;
//
//        for (CreateCatchRequest record : request.getRecords()) {
//            String key = record.getClientTransactionId();
//            if (key == null || key.isBlank()) {
//                rejected++;
//                results.add(syncResult(key, SyncStatus.REJECTED, List.of(),
//                        "clientTransactionId is required for offline records"));
//                continue;
//            }
//            try {
//                CreateOutcome outcome = createRows(record);
//                List<UUID> ids = outcome.rows().stream().map(CatchRecord::getId).toList();
//                if (outcome.created() == 0) {
//                    duplicates++;
//                    results.add(syncResult(key, SyncStatus.DUPLICATE, ids, "Already synchronized"));
//                } else {
//                    applied++;
//                    results.add(syncResult(key, SyncStatus.APPLIED, ids, null));
//                }
//            } catch (BadRequestException e) {
//                rejected++;
//                results.add(syncResult(key, SyncStatus.REJECTED, List.of(), e.getMessage()));
//            }
//            // ConflictException is not caught: the whole batch rolls back and returns 409.
//        }
//
//        return SyncResponse.builder()
//                .clientTransactionId(request.getClientTransactionId())
//                .deviceId(request.getDeviceId())
//                .received(request.getRecords().size())
//                .applied(applied)
//                .duplicates(duplicates)
//                .rejected(rejected)
//                .results(results)
//                .build();
//    }
//
//    private SyncRecordResult syncResult(String key, SyncStatus status, List<UUID> catchIds, String message) {
//        return SyncRecordResult.builder()
//                .clientTransactionId(key).status(status).catchIds(catchIds).message(message).build();
//    }
//
//
//}

package com.mpeda.app.sevice.impl;

import com.mpeda.app.dto.*;
import com.mpeda.app.entity.CatchRecord;
import com.mpeda.app.entity.Procurement;
import com.mpeda.app.enums.CatchStatus;
import com.mpeda.app.enums.SyncStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.mapper.CatchMapper;
import com.mpeda.app.repository.CatchRecordRepository;
import com.mpeda.app.repository.ProcurementRepository;
import com.mpeda.app.sevice.CatchService;
import com.mpeda.app.sevice.SpeciesLookupService;
import com.mpeda.app.utils.PageUtils;
import com.mpeda.app.utils.QuantityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CatchServiceImpl implements CatchService {

    private static final Set<CatchStatus> EDITABLE_STATUSES =
            EnumSet.of(CatchStatus.DRAFT, CatchStatus.SUBMITTED);

    private final CatchRecordRepository catchRepository;
    private final CatchMapper catchMapper;
    private final SpeciesLookupService speciesLookupService;
    private final ProcurementRepository procurementRepository;

    @Autowired
    public CatchServiceImpl(CatchRecordRepository catchRepository,
                            CatchMapper catchMapper,
                            SpeciesLookupService speciesLookupService,
                            ProcurementRepository procurementRepository) {
        this.catchRepository = catchRepository;
        this.catchMapper = catchMapper;
        this.speciesLookupService = speciesLookupService;
        this.procurementRepository = procurementRepository;
    }

    CatchServiceImpl(CatchRecordRepository catchRepository,
                     CatchMapper catchMapper,
                     SpeciesLookupService speciesLookupService) {
        this(catchRepository, catchMapper, speciesLookupService, null);
    }

    // ---------------------------------------------------------------- create

    @Override
    @Transactional
    public List<CatchResponse> createCatch(CreateCatchRequest request) {
        return enrichSpeciesNames(createRows(request, false).rows().stream().map(catchMapper::toResponse).toList());
    }

    private record CreateOutcome(List<CatchRecord> rows, int created) {}

    /** A species can appear more than once in a request only for different hauls. */
    private record ItemKey(UUID speciesId, UUID haulId) {}

    private static ItemKey keyOf(CatchItemRequest item) {
        return new ItemKey(item.getSpeciesId(), item.getHaulId());
    }

    private CreateOutcome createRows(CreateCatchRequest request, boolean storeKey) {
        validateNoDuplicateItems(request.getItems());

        // null when the key must not be stored: no lookup, no idempotency
        String requestKey = storeKey ? request.getClientTransactionId() : null;

        // Phase 1: find rows that already exist and detect key reuse, before saving anything.
        Map<ItemKey, CatchRecord> existingByItem = new HashMap<>();
        for (CatchItemRequest item : request.getItems()) {
            String key = buildClientTxId(requestKey, item);
            if (key == null) continue;
            var existing = catchRepository.findByClientTransactionId(key);
            if (existing.isPresent()) {
                if (!existing.get().getTripId().equals(request.getTripId())) {
                    throw new ConflictException("clientTransactionId '" + requestKey
                            + "' already used for a different trip");
                }
                existingByItem.put(keyOf(item), existing.get());
            }
        }

        // Phase 2: reuse existing rows, create the rest.
        List<CatchRecord> rows = new ArrayList<>();
        int created = 0;
        for (CatchItemRequest item : request.getItems()) {
            CatchRecord existing = existingByItem.get(keyOf(item));
            if (existing != null) {
                rows.add(existing);
                continue;
            }
            CatchRecord catchRecord = catchMapper.toEntity(request, item, buildClientTxId(requestKey, item));
            catchRecord.setCatchNo(generateCatchNo());
            catchRecord.setStatus(CatchStatus.SUBMITTED);
            catchRecord.addLocation(catchMapper.toLocation(item));
            rows.add(catchRepository.save(catchRecord));
            created++;
        }
        return new CreateOutcome(rows, created);
    }

    private void validateNoDuplicateItems(List<CatchItemRequest> items) {
        Set<ItemKey> seen = new HashSet<>();
        for (CatchItemRequest item : items) {
            if (!seen.add(keyOf(item))) {
                throw new BadRequestException("Species " + item.getSpeciesId()
                        + " appears more than once for haul " + item.getHaulId());
            }
        }
    }

    /** Per-item key = request key + ":" + speciesId + ":" + haulId (or "-"); null when no key was sent. */
    private String buildClientTxId(String requestKey, CatchItemRequest item) {
        if (requestKey == null || requestKey.isBlank()) {
            return null;
        }
        return requestKey.trim() + ":" + item.getSpeciesId() + ":"
                + (item.getHaulId() == null ? "-" : item.getHaulId());
    }

    // ------------------------------------------------------------------ read

    @Override
    @Transactional(readOnly = true)
    public CatchResponse getCatch(UUID catchId) {
        return enrichSpeciesName(catchMapper.toResponse(load(catchId)));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CatchResponse> searchCatches(UUID tripId, UUID haulId,
                                                     CatchStatus status, Pageable pageable) {
        PageResponse<CatchResponse> page = PageResponse.from(
                catchRepository.search(tripId, haulId, status, PageUtils.cap(pageable)),
                catchMapper::toSummary);
        enrichSpeciesNames(page.getContent());
        return page;
    }

    @Override
    @Transactional(readOnly = true)
    public TripCatchesResponse getCatchesByTrip(UUID tripId, UUID haulId, CatchStatus status) {
        List<CatchRecord> records = catchRepository.findByTrip(tripId, haulId, status);
        List<CatchResponse> speciesDetails = enrichSpeciesNames(records.stream()
                .map(catchMapper::toResponse)
                .toList());
        enrichAvailableQuantities(tripId, speciesDetails);
        BigDecimal totalQuantity = QuantityUtils.qty(
                records.stream()
                        .map(CatchRecord::getQuantity)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
        );
        return TripCatchesResponse.builder()
                .tripId(tripId)
                .totalRecords(speciesDetails.size())
                .totalQuantity(totalQuantity)
                .speciesDetails(speciesDetails)
                .build();
    }

    private record ProcurementLookupKey(UUID catchId, UUID tripId, UUID speciesId) {}

    private void enrichAvailableQuantities(UUID tripId, List<CatchResponse> speciesDetails) {
        if (speciesDetails == null || speciesDetails.isEmpty()) {
            return;
        }
        Map<ProcurementLookupKey, BigDecimal> latestAvailable = new HashMap<>();
        if (procurementRepository != null && tripId != null) {
            Set<UUID> catchIds = speciesDetails.stream()
                    .map(CatchResponse::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            if (!catchIds.isEmpty()) {
                List<Procurement> procurements = procurementRepository.findActiveByTripIdAndCatchIds(tripId, catchIds);
                for (Procurement p : procurements) {
                    ProcurementLookupKey key = new ProcurementLookupKey(p.getCatchId(), p.getTripId(), p.getSpeciesId());
                    latestAvailable.putIfAbsent(key, p.getAvailableQuantity());
                }
            }
        }
        for (CatchResponse item : speciesDetails) {
            ProcurementLookupKey key = new ProcurementLookupKey(item.getId(), item.getTripId(), item.getSpeciesId());
            BigDecimal available = latestAvailable.get(key);
            if (available == null && item.getQuantity() != null) {
                available = QuantityUtils.qty(item.getQuantity());
            } else if (available != null) {
                available = QuantityUtils.qty(available);
            }
            item.setAvailableQuantity(available);
        }
    }

    // ---------------------------------------------------------------- update

    @Override
    @Transactional
    public List<CatchResponse> updateCatches(List<UpdateCatchRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BadRequestException("At least one catch is required");
        }

        // Validate everything first so nothing changes if any item is bad.
        Set<UUID> ids = new LinkedHashSet<>();
        for (UpdateCatchRequest request : requests) {
            if (request.getCatchId() == null) {
                throw new BadRequestException("catchId is required for every item");
            }
            if (!ids.add(request.getCatchId())) {
                throw new BadRequestException("catchId appears more than once: " + request.getCatchId());
            }
            validateUpdateRequest(request);
        }

        Map<UUID, CatchRecord> byId = loadAll(ids);

        // Check every row's status before changing any.
        for (UpdateCatchRequest request : requests) {
            CatchRecord catchRecord = byId.get(request.getCatchId());
            if (!EDITABLE_STATUSES.contains(catchRecord.getStatus())) {
                throw new ConflictException("Only DRAFT or SUBMITTED catches can be updated, current: "
                        + catchRecord.getStatus() + " (catch " + catchRecord.getId() + ")");
            }
        }

        List<CatchResponse> responses = new ArrayList<>();
        for (UpdateCatchRequest request : requests) {
            CatchRecord catchRecord = byId.get(request.getCatchId());
            catchMapper.applyUpdate(catchRecord, request);
            responses.add(catchMapper.toResponse(catchRepository.save(catchRecord)));
        }
        return enrichSpeciesNames(responses);
    }

    private void validateUpdateRequest(UpdateCatchRequest request) {
        boolean nothingToUpdate = request.getSpeciesId() == null
                && request.getHaulId() == null
                && request.getQuantity() == null
                && request.getUnit() == null
                && request.getTotalBox() == null
                && request.getEstimatedBoxWeight() == null
                && request.getPresentation() == null
                && request.getFishingAreaCode() == null
                && request.getCatchDate() == null
                && request.getCaughtAt() == null
                && request.getFishingGear() == null
                && request.getLatitude() == null
                && request.getLongitude() == null;
        if (nothingToUpdate) {
            throw new BadRequestException("Nothing to update for catch " + request.getCatchId());
        }
        if ((request.getLatitude() == null) != (request.getLongitude() == null)) {
            throw new BadRequestException(
                    "latitude and longitude must be provided together (catch " + request.getCatchId() + ")");
        }
    }

    // ---------------------------------------------------------------- submit

    @Override
    @Transactional
    public List<CatchResponse> submitCatches(List<UUID> catchIds) {
        if (catchIds == null || catchIds.isEmpty()) {
            throw new BadRequestException("At least one catchId is required");
        }

        Set<UUID> ids = new LinkedHashSet<>(catchIds);          // duplicate ids are ignored
        Map<UUID, CatchRecord> byId = loadAll(ids);

        for (UUID id : ids) {
            CatchStatus current = byId.get(id).getStatus();
            if (current != CatchStatus.DRAFT && current != CatchStatus.SUBMITTED) {
                throw new ConflictException("Catch " + id + " cannot be submitted, current: " + current);
            }
        }

        List<CatchResponse> responses = new ArrayList<>();
        for (UUID id : ids) {
            CatchRecord catchRecord = byId.get(id);
            if (catchRecord.getStatus() == CatchStatus.DRAFT) {
                catchRecord.setStatus(CatchStatus.SUBMITTED);
                catchRecord = catchRepository.save(catchRecord);
            }
            responses.add(catchMapper.toResponse(catchRecord));  // already SUBMITTED = idempotent
        }
        return enrichSpeciesNames(responses);
    }

    // ----------------------------------------------------------- offline sync

    @Override
    @Transactional
    public SyncResponse synchronize(OfflineSyncRequest request) {
        List<SyncRecordResult> results = new ArrayList<>();
        int applied = 0, duplicates = 0, rejected = 0;

        for (CreateCatchRequest record : request.getRecords()) {
            String key = record.getClientTransactionId();
            if (key == null || key.isBlank()) {
                rejected++;
                results.add(syncResult(key, SyncStatus.REJECTED, List.of(),
                        "clientTransactionId is required for offline records"));
                continue;
            }
            try {
                CreateOutcome outcome = createRows(record, true);
                List<UUID> ids = outcome.rows().stream().map(CatchRecord::getId).toList();
                if (outcome.created() == 0) {
                    duplicates++;
                    results.add(syncResult(key, SyncStatus.DUPLICATE, ids, "Already synchronized"));
                } else {
                    applied++;
                    results.add(syncResult(key, SyncStatus.APPLIED, ids, null));
                }
            } catch (BadRequestException e) {
                rejected++;
                results.add(syncResult(key, SyncStatus.REJECTED, List.of(), e.getMessage()));
            }
            // ConflictException is not caught: the whole batch rolls back and returns 409.
        }

        return SyncResponse.builder()
                .clientTransactionId(request.getClientTransactionId())
                .deviceId(request.getDeviceId())
                .received(request.getRecords().size())
                .applied(applied)
                .duplicates(duplicates)
                .rejected(rejected)
                .results(results)
                .build();
    }

    private SyncRecordResult syncResult(String key, SyncStatus status, List<UUID> catchIds, String message) {
        return SyncRecordResult.builder()
                .clientTransactionId(key).status(status).catchIds(catchIds).message(message).build();
    }

    // --------------------------------------------------------------- helpers

    private CatchRecord load(UUID catchId) {
        return catchRepository.findById(catchId)
                .orElseThrow(() -> ResourceNotFoundException.of("Catch", catchId));
    }

    /** Loads all ids or throws 404 listing the missing ones. */
    private Map<UUID, CatchRecord> loadAll(Set<UUID> ids) {
        Map<UUID, CatchRecord> byId = catchRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(CatchRecord::getId, Function.identity()));
        List<UUID> missing = ids.stream().filter(id -> !byId.containsKey(id)).toList();
        if (!missing.isEmpty()) {
            throw new ResourceNotFoundException("Catch not found: " + missing);
        }
        return byId;
    }

    private static String generateCatchNo() {
        return "CAT-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }

    private CatchResponse enrichSpeciesName(CatchResponse response) {
        if (response == null) {
            return null;
        }
        enrichSpeciesNames(List.of(response));
        return response;
    }

    /** Resolves distinct speciesIds in a single query against masterdata_db.species. */
    private List<CatchResponse> enrichSpeciesNames(List<CatchResponse> responses) {
        if (responses == null || responses.isEmpty()) {
            return responses;
        }
        Set<UUID> speciesIds = responses.stream()
                .map(CatchResponse::getSpeciesId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (speciesIds.isEmpty()) {
            return responses;
        }
        Map<UUID, String> speciesNames = speciesLookupService.findSpeciesNamesByIds(speciesIds);
        for (CatchResponse response : responses) {
            UUID speciesId = response.getSpeciesId();
            if (speciesId != null) {
                response.setSpeciesName(speciesNames.get(speciesId));
            }
        }
        return responses;
    }
}