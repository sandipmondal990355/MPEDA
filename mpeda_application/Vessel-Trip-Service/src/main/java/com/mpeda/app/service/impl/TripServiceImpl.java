package com.mpeda.app.service.impl;

import com.mpeda.app.dto.*;
import com.mpeda.app.entity.Trip;
import com.mpeda.app.entity.TripEvent;
import com.mpeda.app.enums.TripStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.mapper.TripMapper;
import com.mpeda.app.repository.TripEventRepository;
import com.mpeda.app.repository.TripRepository;
import com.mpeda.app.service.TripService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TripServiceImpl implements TripService {

    private static final String TRIP_STARTED = "TRIP_STARTED";
    private static final String TRIP_COMPLETED = "TRIP_COMPLETED";

    private static final OffsetDateTime MIN_TIME = OffsetDateTime.parse("1970-01-01T00:00:00Z");
    private static final OffsetDateTime MAX_TIME = OffsetDateTime.parse("9999-12-31T23:59:59Z");

    private final TripRepository tripRepository;
    private final TripMapper tripMapper;
    private final TripEventRecorder eventRecorder;
    private final TripEventRepository tripEventRepository;

    public TripServiceImpl(TripRepository tripRepository, TripMapper tripMapper, TripEventRecorder eventRecorder, TripEventRepository tripEventRepository) {
        this.tripRepository = tripRepository;
        this.tripMapper = tripMapper;
        this.eventRecorder = eventRecorder;
        this.tripEventRepository = tripEventRepository;
    }

//    @Override
//    @Transactional
//    public TripResponse createTrip(CreateTripRequest request) {
//        // Replay of the same create request returns the existing draft.
//        var replay = tripRepository.findFirstByVesselIdAndMasterUserIdAndDepartureAtAndStatus(
//                request.getVesselId(), request.getMasterUserId(),
//                request.getPlannedDepartureAt(), TripStatus.DRAFT);
//        if (replay.isPresent()) {
//            return tripMapper.toResponse(replay.get());
//        }
//        if (tripRepository.existsByVesselIdAndStatus(request.getVesselId(), TripStatus.ACTIVE)) {
//            throw new ConflictException("Vessel already has an active trip: " + request.getVesselId());
//        }
//
//        Trip trip = new Trip();
//        trip.setTripNo(generateTripNo());
//        trip.setVesselId(request.getVesselId());
//        trip.setMasterUserId(request.getMasterUserId());
//        trip.setDeparturePortId(request.getDeparturePortId());
//        trip.setDepartureAt(request.getPlannedDepartureAt());
//        trip.setStatus(TripStatus.DRAFT);
//        trip = tripRepository.save(trip);
//
//        Map<String, Object> payload = new HashMap<>();
//        payload.put("tripNo", trip.getTripNo());
//        payload.put("plannedDepartureAt", request.getPlannedDepartureAt().toString());
//        eventRecorder.record(trip, TRIP_CREATED, request.getMasterUserId(), payload);
//
//        return tripMapper.toResponse(trip);
//    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TripResponse> searchTrips(TripSearchCriteria criteria, Pageable pageable) {
        if (criteria.getDateFrom() != null && criteria.getDateTo() != null
                && criteria.getDateFrom().isAfter(criteria.getDateTo())) {
            throw new BadRequestException("dateFrom must not be after dateTo");
        }
        Page<Trip> page = tripRepository.search(
                criteria.getVesselId(),
                criteria.getStatus(),
                criteria.getDateFrom() == null ? MIN_TIME : criteria.getDateFrom(),
                criteria.getDateTo() == null ? MAX_TIME : criteria.getDateTo(),
                PageUtils.cap(pageable));

        // One query for the whole page instead of one per trip.
        Map<UUID, Map<String, Object>> started = new HashMap<>();
        Map<UUID, Map<String, Object>> completed = new HashMap<>();
        List<UUID> ids = page.getContent().stream().map(Trip::getId).toList();
        if (!ids.isEmpty()) {
            for (TripEvent e : tripEventRepository.findByTrip_IdInAndEventTypeIn(
                    ids, List.of(TRIP_STARTED, TRIP_COMPLETED))) {
                (TRIP_STARTED.equals(e.getEventType()) ? started : completed)
                        .put(e.getTrip().getId(), e.getPayloadJson());
            }
        }
        return PageResponse.from(page,
                t -> tripMapper.toResponse(t, started.get(t.getId()), completed.get(t.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public TripResponse getTrip(UUID tripId) {
        return toDetailed(load(tripId));
    }
//
//    @Override
//    @Transactional
//    public TripResponse updateTrip(UUID tripId, UpdateTripRequest request) {
//        if (request.getPlannedArrivalAt() == null && request.getFishingArea() == null
//                && request.getNotes() == null) {
//            throw new BadRequestException("At least one of plannedArrivalAt, fishingArea, notes is required");
//        }
//        Trip trip = load(tripId);
//        if (trip.getStatus() == TripStatus.CLOSED || trip.getStatus() == TripStatus.CANCELLED) {
//            throw new ConflictException("Trip is " + trip.getStatus() + " and cannot be updated");
//        }
//        if (request.getPlannedArrivalAt() != null && trip.getDepartureAt() != null
//                && request.getPlannedArrivalAt().isBefore(trip.getDepartureAt())) {
//            throw new BadRequestException("plannedArrivalAt must not be before departure");
//        }
//
//        if (request.getFishingArea() != null) {
//            trip.setFishingAreaCode(request.getFishingArea().trim());
//        }
//        if (request.getPlannedArrivalAt() != null || request.getNotes() != null) {
//            Map<String, Object> payload = new HashMap<>();
//            if (request.getPlannedArrivalAt() != null) {
//                payload.put("plannedArrivalAt", request.getPlannedArrivalAt().toString());
//            }
//            if (request.getNotes() != null) {
//                payload.put("notes", request.getNotes());
//            }
//            eventRecorder.record(trip, TRIP_UPDATED, trip.getMasterUserId(), payload);
//        }
//        return tripMapper.toResponse(tripRepository.save(trip));
//    }

    @Override
    @Transactional
    public TripResponse startTrip(StartTripRequest request) {
        // Replay of the same start request returns the trip already created.
        var replay = tripRepository.findFirstByVesselIdAndMasterUserIdAndDepartureAt(
                request.getVesselId(), request.getMasterUserId(), request.getDepartureAt());
        if (replay.isPresent()) {
            return toDetailed(replay.get());
        }
        if (request.getExpectedReturnAt().isBefore(request.getDepartureAt())) {
            throw new BadRequestException("expectedReturnAt must not be before departureAt");
        }
        if (tripRepository.existsByVesselIdAndStatus(request.getVesselId(), TripStatus.ACTIVE)) {
            throw new ConflictException("Vessel already has an active trip: " + request.getVesselId());
        }

        Trip trip = new Trip();
        trip.setTripNo(generateTripNo());
        trip.setVesselId(request.getVesselId());
        trip.setMasterUserId(request.getMasterUserId());
        trip.setCaptainName(request.getCaptainName().trim());
        trip.setDeparturePortId(request.getDeparturePortId());
        trip.setDepartureAt(request.getDepartureAt());
        trip.setDepartureTime(request.getDepartureTime());
        trip.setExpectedReturnAt(request.getExpectedReturnAt());
        trip.setCrewMemberSize(request.getCrewMemberSize());
        trip.setStatus(TripStatus.ACTIVE);
        trip = tripRepository.save(trip);

        Map<String, Object> payload = new HashMap<>();
        payload.put("latitude", request.getLatitude());
        payload.put("longitude", request.getLongitude());
        payload.put("departureAt", request.getDepartureAt().toString());
        eventRecorder.record(trip, TRIP_STARTED, request.getMasterUserId(), payload);

        return tripMapper.toResponse(trip, payload, null);
    }

    @Override
    @Transactional
    public TripResponse recordArrival(UUID tripId, RecordArrivalRequest request) {
        Trip trip = load(tripId);

        if (trip.getStatus() == TripStatus.ARRIVED) {
            if (sameInstant(trip.getArrivalAt(), request.getArrivalAt())) {
                return toDetailed(trip);                          // idempotent replay
            }
            throw new ConflictException("Arrival already recorded with a different time");
        }
        if (trip.getStatus() != TripStatus.ACTIVE) {
            throw new ConflictException(
                    "Arrival can only be recorded for an ACTIVE trip, current: " + trip.getStatus());
        }
        if (trip.getDepartureAt() != null && request.getArrivalAt().isBefore(trip.getDepartureAt())) {
            throw new BadRequestException("arrivalAt must not be before departure");
        }

        trip.setArrivalAt(request.getArrivalAt());
        trip.setStatus(TripStatus.ARRIVED);
        trip = tripRepository.save(trip);

        Map<String, Object> payload = new HashMap<>();
        payload.put("latitude", request.getLatitude());
        payload.put("longitude", request.getLongitude());
        payload.put("arrivalAt", request.getArrivalAt().toString());
        eventRecorder.record(trip, TRIP_COMPLETED, trip.getMasterUserId(), payload);

        return tripMapper.toResponse(trip, payloadOf(trip.getId(), TRIP_STARTED), payload);
    }

    // ---- helpers ----

    private TripResponse toDetailed(Trip trip) {
        return tripMapper.toResponse(trip,
                payloadOf(trip.getId(), TRIP_STARTED),
                payloadOf(trip.getId(), TRIP_COMPLETED));
    }

    private Map<String, Object> payloadOf(UUID tripId, String eventType) {
        return tripEventRepository
                .findFirstByTrip_IdAndEventTypeOrderByEventAtDesc(tripId, eventType)
                .map(TripEvent::getPayloadJson)
                .orElse(null);
    }

    private Trip load(UUID tripId) {
        return tripRepository.findById(tripId)
                .orElseThrow(() -> ResourceNotFoundException.of("Trip", tripId));
    }

    private static boolean sameInstant(OffsetDateTime a, OffsetDateTime b) {
        return a != null && b != null && a.toInstant().equals(b.toInstant());
    }

    private static String generateTripNo() {
        return "TRP-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }

//    private Trip load(UUID tripId) {
//        return tripRepository.findById(tripId)
//                .orElseThrow(() -> ResourceNotFoundException.of("Trip", tripId));
//    }
//
//    private static boolean sameInstant(OffsetDateTime a, OffsetDateTime b) {
//        return a != null && b != null && a.toInstant().equals(b.toInstant());
//    }
//
//    private static String generateTripNo() {
//        return "TRP-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
//                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
//    }
}