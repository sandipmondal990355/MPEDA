package com.mpeda.app.controller;

import com.mpeda.app.dto.*;
import com.mpeda.app.enums.TripStatus;
import com.mpeda.app.service.HaulService;
import com.mpeda.app.service.LandingService;
import com.mpeda.app.service.TripEventService;
import com.mpeda.app.service.TripService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/trips")
@Validated
public class TripController {

    private final TripService tripService;
    private final HaulService haulService;
    private final TripEventService tripEventService;
    private final LandingService landingService;

    public TripController(TripService tripService, HaulService haulService, TripEventService tripEventService, LandingService landingService) {
        this.tripService = tripService;
        this.haulService = haulService;
        this.tripEventService = tripEventService;
        this.landingService = landingService;
    }

    // 1. Create trip
    // POST - http://localhost:8083/api/v1/trips
//    @PostMapping
//    public ResponseEntity<TripResponse> createTrip(@Valid @RequestBody CreateTripRequest request) {
//        return ResponseEntity.status(HttpStatus.CREATED).body(tripService.createTrip(request));
//    }

    // 2. Search trips
    // GET - http://localhost:8083/api/v1/trips?vesselId=7f1c2a90-3b6e-4c1d-9a55-0a1b2c3d4e5f&status=ACTIVE&dateFrom=2026-10-01T00:00:00Z&dateTo=2026-10-31T23:59:59Z&page=0&size=20
    @GetMapping
    public ResponseEntity<PageResponse<TripResponse>> searchTrips(
            @RequestParam(required = false) UUID vesselId,
            @RequestParam(required = false) TripStatus status,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateTo,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        TripSearchCriteria criteria = new TripSearchCriteria(vesselId, status, dateFrom, dateTo);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(tripService.searchTrips(criteria, pageable));
    }

    // 3. Get trip
    // GET - http://localhost:8083/api/v1/trips/{tripId}
    @GetMapping("/{tripId}")
    public ResponseEntity<TripResponse> getTrip(@PathVariable UUID tripId) {
        return ResponseEntity.ok(tripService.getTrip(tripId));
    }

    // 4. Update trip
    // PUT - http://localhost:8083/api/v1/trips/{tripId}
//    @PutMapping("/{tripId}")
//    public ResponseEntity<TripResponse> updateTrip(@PathVariable UUID tripId,
//                                                   @Valid @RequestBody UpdateTripRequest request) {
//        return ResponseEntity.ok(tripService.updateTrip(tripId, request));
//    }

    // 5. Start trip
    // POST - http://localhost:8083/api/v1/trips/{tripId}/start
    @PostMapping("/start")
    public ResponseEntity<TripResponse> startTrip(@Valid @RequestBody StartTripRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tripService.startTrip(request));
    }

    // 6. Record arrival
    // POST - http://localhost:8083/api/v1/trips/{tripId}/arrival
    @PostMapping("/{tripId}/arrival")
    public ResponseEntity<TripResponse> recordArrival(@PathVariable UUID tripId,
                                                      @Valid @RequestBody RecordArrivalRequest request) {
        return ResponseEntity.ok(tripService.recordArrival(tripId, request));
    }

    // 7. Create haul
    // POST - http://localhost:8083/api/v1/trips/{tripId}/hauls
    @PostMapping("/{tripId}/hauls")
    public ResponseEntity<HaulResponse> createHaul(@PathVariable UUID tripId,
                                                   @Valid @RequestBody CreateHaulRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(haulService.createHaul(tripId, request));
    }

    // 9. List hauls
    // GET - http://localhost:8083/api/v1/trips/{tripId}/hauls
    @GetMapping("/{tripId}/hauls")
    public ResponseEntity<PageResponse<HaulResponse>> listHauls(
            @PathVariable UUID tripId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "startedAt"));
        return ResponseEntity.ok(haulService.listHauls(tripId, pageable));
    }

    // 10. Get GPS trail
    // GET - http://localhost:8083/api/v1/trips/{tripId}/gps-trail
    @GetMapping("/{tripId}/gps-trail")
    public ResponseEntity<List<GpsPointResponse>> getGpsTrail(
            @PathVariable UUID tripId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to) {

        return ResponseEntity.ok(haulService.getGpsTrail(tripId, from, to));
    }

    // 11. Offline sync
    // POST - http://localhost:8083/api/v1/trips/offline-sync
    @PostMapping("/offline-sync")
    public ResponseEntity<SyncResponse> synchronize(@Valid @RequestBody OfflineSyncRequest request) {
        return ResponseEntity.ok(tripEventService.synchronize(request));
    }

    // 12. Trip event history
    // GET - http://localhost:8083/api/v1/trips/{tripId}/events
    @GetMapping("/{tripId}/events")
    public ResponseEntity<PageResponse<TripEventResponse>> getTripEvents(
            @PathVariable UUID tripId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "eventAt"));
        return ResponseEntity.ok(tripEventService.getTripEvents(tripId, pageable));
    }

    @GetMapping("/today")
    public ResponseEntity<HomePortLandingResponse> getTodaysLandings(
            @RequestParam(required = false) UUID homePortId,
            @RequestParam(required = false) String homePortName,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "arrivalAt"));
        return ResponseEntity.ok(landingService.getTodaysLandings(homePortId, homePortName, pageable));
    }

    // GET - http://localhost:8083/api/v1/trips/today/count
    @GetMapping("/today/count")
    public ResponseEntity<TodayCountResponse> getTodayCounts() {
        return ResponseEntity.ok(landingService.getTodayCounts());
    }
}
