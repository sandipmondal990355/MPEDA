package com.mpeda.app.sevice.impl;

import com.mpeda.app.dto.CatchQuantityRequest;
import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.landing.CreateLandingRequest;
import com.mpeda.app.dto.landing.LandingItemResponse;
import com.mpeda.app.dto.landing.LandingResponse;
import com.mpeda.app.dto.landing.UpdateLandingRequest;
import com.mpeda.app.entity.CatchRecord;
import com.mpeda.app.entity.Landing;
import com.mpeda.app.entity.LandingItem;
import com.mpeda.app.enums.CatchStatus;
import com.mpeda.app.enums.LandingStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.mapper.LandingMapper;
import com.mpeda.app.repository.*;
import com.mpeda.app.sevice.LandingService;
import com.mpeda.app.utils.PageUtils;
import com.mpeda.app.utils.QuantityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LandingServiceImpl implements LandingService {

    private final LandingRepository landingRepository;
    private final LandingItemRepository landingItemRepository;
    private final LotRepository lotRepository;
    private final LotItemRepository lotItemRepository;
    private final CatchRecordRepository catchRepository;
    private final LandingMapper landingMapper;

    @Override
    @Transactional
    public LandingResponse createLanding(CreateLandingRequest request) {
        requireGpsPair(request.getLatitude(), request.getLongitude());

        var replay = landingRepository.findFirstByTripIdAndLandingCentreIdAndLandedAt(
                request.getTripId(), request.getLandingCentreId(), request.getLandedAt());
        if (replay.isPresent()) {
            return landingMapper.toResponse(replay.get());               // idempotent replay
        }
        if (landingRepository.existsByTripIdAndLandingCentreIdAndStatus(
                request.getTripId(), request.getLandingCentreId(), LandingStatus.OPEN)) {
            throw new ConflictException("Trip already has an OPEN landing at this landing centre");
        }

        Landing landing = landingMapper.toLanding(request);
        landing.setStatus(LandingStatus.OPEN);
        return landingMapper.toResponse(landingRepository.save(landing));
    }

    @Override
    @Transactional
    public LandingResponse getLanding(UUID landingId) {
        return landingMapper.toResponse(load(landingId));
    }

    @Override
    @Transactional
    public PageResponse<LandingResponse> searchLandings(UUID tripId, UUID landingCentreId,
                                                        LandingStatus status, Pageable pageable) {
        return PageResponse.from(
                landingRepository.search(tripId, landingCentreId, status, PageUtils.cap(pageable)),
                landingMapper::toResponse);
    }

    @Override
    @Transactional
    public LandingResponse updateLanding(UUID landingId, UpdateLandingRequest request) {
        boolean fieldChange = request.getLandingCentreId() != null || request.getLandedAt() != null
                || request.getLatitude() != null || request.getLongitude() != null;
        if (!fieldChange && request.getStatus() == null) {
            throw new BadRequestException("At least one field is required to update");
        }
        requireGpsPair(request.getLatitude(), request.getLongitude());

        Landing landing = load(landingId);
        if (fieldChange) {
            if (landing.getStatus() != LandingStatus.OPEN) {
                throw new ConflictException("Only OPEN landings can be edited, current: " + landing.getStatus());
            }
            if (request.getLandingCentreId() != null) landing.setLandingCentreId(request.getLandingCentreId());
            if (request.getLandedAt() != null) landing.setLandedAt(request.getLandedAt());
            landingMapper.applyGps(landing, request.getLatitude(), request.getLongitude());
        }
        if (request.getStatus() != null) {
            changeStatus(landing, request.getStatus());
        }
        return landingMapper.toResponse(landingRepository.save(landing));
    }

    @Override
    @Transactional
    public void deleteLanding(UUID landingId) {
        Landing landing = load(landingId);
        if (landing.getStatus() != LandingStatus.OPEN) {
            throw new ConflictException("Only OPEN landings can be deleted, current: " + landing.getStatus());
        }
        if (lotRepository.existsByLandingId(landingId)) {
            throw new ConflictException("Landing has lots and cannot be deleted");
        }
        landingRepository.delete(landing);                               // items removed by cascade
    }

    @Override
    @Transactional
    public LandingItemResponse addItem(UUID landingId, CatchQuantityRequest request) {
        Landing landing = load(landingId);
        if (landing.getStatus() != LandingStatus.OPEN) {
            throw new ConflictException("Items can only be added to an OPEN landing, current: " + landing.getStatus());
        }
        CatchRecord catchRecord = catchRepository.findById(request.getCatchId())
                .orElseThrow(() -> ResourceNotFoundException.of("Catch", request.getCatchId()));

        if (!catchRecord.getTripId().equals(landing.getTripId())) {
            throw new BadRequestException("Catch does not belong to the trip of this landing");
        }
        if (catchRecord.getStatus() != CatchStatus.SUBMITTED && catchRecord.getStatus() != CatchStatus.VALIDATED) {
            throw new ConflictException("Catch must be SUBMITTED or VALIDATED, current: " + catchRecord.getStatus());
        }
        String unit = QuantityUtils.normalizeUnit(request.getUnit());
        if (!unit.equals(catchRecord.getUnit())) {
            throw new BadRequestException("unit must match the catch unit: " + catchRecord.getUnit());
        }

        BigDecimal quantity = QuantityUtils.qty(request.getQuantity());
        var existing = landingItemRepository.findByLandingIdAndCatchId(landingId, request.getCatchId());
        if (existing.isPresent()) {
            if (existing.get().getQuantity().compareTo(quantity) == 0) {
                return landingMapper.toItemResponse(existing.get());     // idempotent replay
            }
            throw new ConflictException("Catch already added to this landing with a different quantity; delete the item first");
        }

        BigDecimal alreadyLanded = landingItemRepository.sumLandedByCatchId(request.getCatchId(), LandingStatus.REJECTED);
        BigDecimal remaining = catchRecord.getQuantity().subtract(alreadyLanded == null ? BigDecimal.ZERO : alreadyLanded);
        if (quantity.compareTo(remaining) > 0) {
            throw new ConflictException("Landed quantity exceeds the remaining catch quantity: " + remaining);
        }

        return landingMapper.toItemResponse(landingItemRepository.save(landingMapper.toItem(landing, request)));
    }

    @Override
    @Transactional
    public void deleteItem(UUID landingId, UUID itemId) {
        Landing landing = load(landingId);
        if (landing.getStatus() != LandingStatus.OPEN) {
            throw new ConflictException("Items can only be removed from an OPEN landing, current: " + landing.getStatus());
        }
        LandingItem item = landingItemRepository.findById(itemId)
                .filter(i -> i.getLanding().getId().equals(landingId))
                .orElseThrow(() -> ResourceNotFoundException.of("Landing item", itemId));
        if (lotItemRepository.existsAllocation(landingId, item.getCatchId())) {
            throw new ConflictException("Item is already used by a lot");
        }
        landingItemRepository.delete(item);
    }

    // ---- helpers ----

    private Landing load(UUID landingId) {
        return landingRepository.findById(landingId)
                .orElseThrow(() -> ResourceNotFoundException.of("Landing", landingId));
    }

    private void requireGpsPair(BigDecimal latitude, BigDecimal longitude) {
        if ((latitude == null) != (longitude == null)) {
            throw new BadRequestException("latitude and longitude must be provided together");
        }
    }

    private void changeStatus(Landing landing, LandingStatus target) {
        LandingStatus current = landing.getStatus();
        if (current == target) {
            return;
        }
        if (current != LandingStatus.OPEN) {
            throw new ConflictException("Landing in status " + current + " cannot change to " + target);
        }
        if (target == LandingStatus.CLOSED && landing.getItems().isEmpty()) {
            throw new ConflictException("A landing needs at least one item before it can be closed");
        }
        landing.setStatus(target);
    }
}