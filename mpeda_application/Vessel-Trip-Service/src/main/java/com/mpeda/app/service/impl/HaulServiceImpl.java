package com.mpeda.app.service.impl;

import com.mpeda.app.dto.*;
import com.mpeda.app.entity.Haul;
import com.mpeda.app.entity.HaulLocation;
import com.mpeda.app.entity.Trip;
import com.mpeda.app.enums.TripStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.mapper.HaulMapper;
import com.mpeda.app.repository.HaulLocationRepository;
import com.mpeda.app.repository.HaulRepository;
import com.mpeda.app.repository.TripRepository;
import com.mpeda.app.service.HaulService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class HaulServiceImpl implements HaulService {

    private static final String HAUL_CREATED = "HAUL_CREATED";

    private static final OffsetDateTime MIN_TIME = OffsetDateTime.parse("1970-01-01T00:00:00Z");
    private static final OffsetDateTime MAX_TIME = OffsetDateTime.parse("9999-12-31T23:59:59Z");

    private final TripRepository tripRepository;
    private final HaulRepository haulRepository;
    private final HaulLocationRepository locationRepository;
    private final HaulMapper haulMapper;
    private final TripEventRecorder eventRecorder;

    public HaulServiceImpl(TripRepository tripRepository, HaulRepository haulRepository, HaulLocationRepository locationRepository, HaulMapper haulMapper, TripEventRecorder eventRecorder) {
        this.tripRepository = tripRepository;
        this.haulRepository = haulRepository;
        this.locationRepository = locationRepository;
        this.haulMapper = haulMapper;
        this.eventRecorder = eventRecorder;
    }

    @Override
    @Transactional
    public HaulResponse createHaul(UUID tripId, CreateHaulRequest request) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> ResourceNotFoundException.of("Trip", tripId));
        if (trip.getStatus() != TripStatus.ACTIVE) {
            throw new ConflictException(
                    "Hauls can only be added to an ACTIVE trip, current: " + trip.getStatus());
        }

        String haulNo = request.getHaulNo().trim();
        var existing = haulRepository.findByTripIdAndHaulNo(tripId, haulNo);
        if (existing.isPresent()) {
            Haul haul = existing.get();
            boolean sameRequest = Objects.equals(haul.getGearId(), request.getGearId())
                    && haul.getStartedAt() != null
                    && haul.getStartedAt().toInstant().equals(request.getStartedAt().toInstant());
            if (sameRequest) {
                return haulMapper.toHaulResponse(haul);           // idempotent replay
            }
            throw new ConflictException("Haul number already exists for this trip: " + haulNo);
        }
        if (trip.getDepartureAt() != null && request.getStartedAt().isBefore(trip.getDepartureAt())) {
            throw new BadRequestException("startedAt must not be before trip departure");
        }

        Haul haul = haulMapper.toHaul(request);
        haul.setTrip(trip);
        haul = haulRepository.save(haul);

        Map<String, Object> payload = new HashMap<>();
        payload.put("haulId", haul.getId().toString());
        payload.put("haulNo", haulNo);
        eventRecorder.record(trip, HAUL_CREATED, trip.getMasterUserId(), payload);

        return haulMapper.toHaulResponse(haul);
    }

    @Override
    @Transactional
    public GpsPointResponse captureGpsPoint(UUID haulId, GpsPointRequest request) {
        Haul haul = haulRepository.findById(haulId)
                .orElseThrow(() -> ResourceNotFoundException.of("Haul", haulId));

        HaulLocation location = haulMapper.toLocation(request);
        var duplicate = locationRepository.findFirstByHaulIdAndCapturedAtAndLatitudeAndLongitude(
                haulId, location.getCapturedAt(), location.getLatitude(), location.getLongitude());
        if (duplicate.isPresent()) {
            return haulMapper.toGpsPointResponse(duplicate.get());   // idempotent replay
        }

        location.setHaul(haul);
        return haulMapper.toGpsPointResponse(locationRepository.save(location));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<HaulResponse> listHauls(UUID tripId, Pageable pageable) {
        requireTrip(tripId);
        return PageResponse.from(
                haulRepository.findByTripId(tripId, PageUtils.cap(pageable)),
                haulMapper::toHaulResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GpsPointResponse> getGpsTrail(UUID tripId, OffsetDateTime from, OffsetDateTime to) {
        requireTrip(tripId);
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("from must not be after to");
        }
        return locationRepository
                .findTrail(tripId, from == null ? MIN_TIME : from, to == null ? MAX_TIME : to)
                .stream()
                .map(haulMapper::toGpsPointResponse)
                .toList();
    }

    private void requireTrip(UUID tripId) {
        if (!tripRepository.existsById(tripId)) {
            throw ResourceNotFoundException.of("Trip", tripId);
        }
    }
}