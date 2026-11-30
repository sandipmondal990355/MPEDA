package com.mpeda.app.sevice.impl;

import com.mpeda.app.dto.CatchQuantityRequest;
import com.mpeda.app.dto.CatchResponse;
import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.TraceabilityResponse;
import com.mpeda.app.dto.lot.CreateLotRequest;
import com.mpeda.app.dto.lot.LotResponse;
import com.mpeda.app.dto.lot.UpdateLotRequest;
import com.mpeda.app.entity.*;
import com.mpeda.app.enums.LandingStatus;
import com.mpeda.app.enums.LotStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.mapper.CatchMapper;
import com.mpeda.app.mapper.LandingMapper;
import com.mpeda.app.mapper.LotMapper;
import com.mpeda.app.repository.CatchRecordRepository;
import com.mpeda.app.repository.LandingRepository;
import com.mpeda.app.repository.LotItemRepository;
import com.mpeda.app.repository.LotRepository;
import com.mpeda.app.sevice.LotService;
import com.mpeda.app.utils.PageUtils;
import com.mpeda.app.utils.QuantityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LotServiceImpl implements LotService {

    private static final UUID NO_LOT = new UUID(0L, 0L);

    private final LotRepository lotRepository;
    private final LotItemRepository lotItemRepository;
    private final LandingRepository landingRepository;
    private final CatchRecordRepository catchRepository;
    private final LotMapper lotMapper;
    private final LandingMapper landingMapper;
    private final CatchMapper catchMapper;

    @Override
    @Transactional
    public LotResponse createLot(CreateLotRequest request) {
        String lotNo = request.getLotNo().trim();
        String unit = QuantityUtils.normalizeUnit(request.getUnit());
        BigDecimal quantity = QuantityUtils.qty(request.getQuantity());

        var existing = lotRepository.findByLotNo(lotNo);
        if (existing.isPresent()) {
            Lot lot = existing.get();
            boolean sameRequest = lot.getLanding().getId().equals(request.getLandingId())
                    && lot.getQuantity().compareTo(quantity) == 0
                    && lot.getUnit().equals(unit);
            if (sameRequest) {
                return lotMapper.toResponse(lot);                        // idempotent replay
            }
            throw new ConflictException("Lot number already exists: " + lotNo);
        }

        Landing landing = landingRepository.findById(request.getLandingId())
                .orElseThrow(() -> new BadRequestException("Landing not found: " + request.getLandingId()));
        if (landing.getStatus() == LandingStatus.REJECTED) {
            throw new ConflictException("Lots cannot be created from a REJECTED landing");
        }

        Lot lot = new Lot();
        lot.setLotNo(lotNo);
        lot.setLanding(landing);
        lot.setQuantity(quantity);
        lot.setUnit(unit);
        lot.setStatus(LotStatus.CREATED);
        allocate(lot, landing, quantity, unit, request.getItems(), NO_LOT);

        return lotMapper.toResponse(lotRepository.save(lot));
    }

    @Override
    @Transactional(readOnly = true)
    public LotResponse getLot(UUID lotId) {
        return lotMapper.toResponse(load(lotId));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<LotResponse> searchLots(UUID landingId, LotStatus status, Pageable pageable) {
        return PageResponse.from(
                lotRepository.search(landingId, status, PageUtils.cap(pageable)), lotMapper::toResponse);
    }

    @Override
    @Transactional
    public LotResponse updateLot(UUID lotId, UpdateLotRequest request) {
        if (request.getQuantity() == null && request.getUnit() == null
                && request.getItems() == null && request.getStatus() == null) {
            throw new BadRequestException("At least one field is required to update");
        }
        Lot lot = load(lotId);

        boolean rebuild = request.getQuantity() != null || request.getUnit() != null || request.getItems() != null;
        if (rebuild) {
            if (lot.getStatus() != LotStatus.CREATED) {
                throw new ConflictException("Quantity, unit and items can only change while the lot is CREATED, current: "
                        + lot.getStatus());
            }
            String unit = request.getUnit() != null ? QuantityUtils.normalizeUnit(request.getUnit()) : lot.getUnit();
            BigDecimal quantity = request.getQuantity() != null
                    ? QuantityUtils.qty(request.getQuantity()) : lot.getQuantity();
            lot.setQuantity(quantity);
            lot.setUnit(unit);
            allocate(lot, lot.getLanding(), quantity, unit, request.getItems(), lot.getId());
        }
        if (request.getStatus() != null) {
            changeStatus(lot, request.getStatus());
        }
        return lotMapper.toResponse(lotRepository.save(lot));
    }

    @Override
    @Transactional
    public void deleteLot(UUID lotId) {
        Lot lot = load(lotId);
        if (lot.getStatus() != LotStatus.CREATED) {
            throw new ConflictException("Only CREATED lots can be deleted, current: " + lot.getStatus());
        }
        lotRepository.delete(lot);                                       // items removed by cascade
    }

    @Override
    @Transactional(readOnly = true)
    public TraceabilityResponse getTraceability(UUID lotId) {
        Lot lot = load(lotId);
        Set<UUID> catchIds = lot.getItems().stream()
                .map(LotItem::getCatchId).collect(Collectors.toCollection(LinkedHashSet::new));

        List<CatchResponse> catches = catchRepository.findAllById(catchIds).stream()
                .sorted(byCatchTime())
                .map(catchMapper::toResponse)
                .toList();

        return TraceabilityResponse.builder()
                .lot(lotMapper.toResponse(lot))
                .landing(landingMapper.toResponse(lot.getLanding()))
                .catches(catches)
                .build();
    }

    // ---- helpers ----

    private Lot load(UUID lotId) {
        return lotRepository.findById(lotId)
                .orElseThrow(() -> ResourceNotFoundException.of("Lot", lotId));
    }

    private void changeStatus(Lot lot, LotStatus target) {
        LotStatus current = lot.getStatus();
        if (current == target) {
            return;
        }
        boolean allowed = (current == LotStatus.CREATED && (target == LotStatus.AVAILABLE || target == LotStatus.CLOSED))
                || (current == LotStatus.AVAILABLE && target == LotStatus.CLOSED);
        if (!allowed) {
            throw new ConflictException("Lot status cannot change from " + current + " to " + target);
        }
        lot.setStatus(target);
    }

    /** Replaces the lot's items, either from the request or oldest catch first. */
    private void allocate(Lot lot, Landing landing, BigDecimal quantity, String unit,
                          List<CatchQuantityRequest> requested, UUID excludeLotId) {

        Map<UUID, BigDecimal> allocated = new HashMap<>();
        for (Object[] row : lotItemRepository.allocatedByCatch(landing.getId(), excludeLotId)) {
            allocated.put((UUID) row[0], (BigDecimal) row[1]);
        }

        // Stock still free per catch, for landing items in the lot's unit.
        Map<UUID, BigDecimal> available = new LinkedHashMap<>();
        for (LandingItem li : landing.getItems()) {
            if (li.getUnit().equals(unit)) {
                available.put(li.getCatchId(),
                        li.getQuantity().subtract(allocated.getOrDefault(li.getCatchId(), BigDecimal.ZERO)));
            }
        }

        Map<UUID, BigDecimal> chosen = new LinkedHashMap<>();
        if (requested != null && !requested.isEmpty()) {
            BigDecimal sum = BigDecimal.ZERO;
            for (CatchQuantityRequest item : requested) {
                if (chosen.containsKey(item.getCatchId())) {
                    throw new BadRequestException("Catch appears more than once in items: " + item.getCatchId());
                }
                if (item.getUnit() != null && !QuantityUtils.normalizeUnit(item.getUnit()).equals(unit)) {
                    throw new BadRequestException("Item unit must match the lot unit: " + unit);
                }
                BigDecimal free = available.get(item.getCatchId());
                if (free == null) {
                    throw new BadRequestException("Catch " + item.getCatchId() + " is not part of this landing");
                }
                BigDecimal q = QuantityUtils.qty(item.getQuantity());
                if (q.compareTo(free) > 0) {
                    throw new ConflictException("Quantity for catch " + item.getCatchId()
                            + " exceeds the available " + free);
                }
                chosen.put(item.getCatchId(), q);
                sum = sum.add(q);
            }
            if (sum.compareTo(quantity) != 0) {
                throw new BadRequestException("Sum of item quantities (" + sum
                        + ") must equal the lot quantity (" + quantity + ")");
            }
        } else {
            BigDecimal remaining = quantity;
            for (UUID catchId : oldestFirst(available.keySet())) {
                if (remaining.signum() <= 0) break;
                BigDecimal free = available.get(catchId);
                if (free.signum() <= 0) continue;
                BigDecimal take = free.min(remaining);
                chosen.put(catchId, take);
                remaining = remaining.subtract(take);
            }
            if (remaining.signum() > 0) {
                throw new ConflictException("Lot quantity exceeds the stock available in the landing (short by "
                        + remaining + ")");
            }
        }

        lot.getItems().clear();
        chosen.forEach((catchId, q) -> {
            LotItem item = new LotItem();
            item.setCatchId(catchId);
            item.setQuantity(q);
            lot.addItem(item);
        });
    }

    private List<UUID> oldestFirst(Collection<UUID> catchIds) {
        return catchRepository.findAllById(catchIds).stream()
                .sorted(byCatchTime())
                .map(CatchRecord::getId)
                .toList();
    }

    private Comparator<CatchRecord> byCatchTime() {
        return Comparator.comparing(CatchRecord::getCaughtAt, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(CatchRecord::getCreatedAt);
    }
}
