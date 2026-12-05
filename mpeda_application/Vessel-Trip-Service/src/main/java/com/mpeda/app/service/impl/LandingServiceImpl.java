package com.mpeda.app.service.impl;

import com.mpeda.app.client.MasterDataClient;
import com.mpeda.app.dto.HomePortLandingResponse;
import com.mpeda.app.dto.LandingTripDto;
import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.TodayCountResponse;
import com.mpeda.app.dto.client.HarbourDto;
import com.mpeda.app.dto.client.VesselDto;
import com.mpeda.app.entity.Trip;
import com.mpeda.app.enums.ArrivalScheduleStatus;
import com.mpeda.app.enums.TripStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.repository.TripRepository;
import com.mpeda.app.service.LandingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
public class LandingServiceImpl implements LandingService {

    /** A trip has "landed" once arrival is recorded; cancelled/active trips never count. */
    private static final List<TripStatus> LANDED_STATUSES = List.of(TripStatus.ARRIVED, TripStatus.CLOSED);
    private static final DateTimeFormatter ARRIVAL_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final TripRepository tripRepository;
    private final MasterDataClient masterDataClient;
    private final String timezone;
    private final Clock clock;

    @Autowired
    public LandingServiceImpl(TripRepository tripRepository,
                              MasterDataClient masterDataClient,
                              @Value("${app.timezone:Asia/Kolkata}") String timezone) {
        this(tripRepository, masterDataClient, timezone, Clock.systemDefaultZone());
    }

    LandingServiceImpl(TripRepository tripRepository,
                       MasterDataClient masterDataClient,
                       String timezone,
                       Clock clock) {
        this.tripRepository = tripRepository;
        this.masterDataClient = masterDataClient;
        this.timezone = timezone;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public HomePortLandingResponse getTodaysLandings(UUID homePortId, String homePortName, Pageable pageable) {
        if (homePortId == null && (homePortName == null || homePortName.isBlank())) {
            throw new BadRequestException("Either homePortId or homePortName is required");
        }

        // 1. Resolve the harbour in Master-Data (trips only store departure_port_id)
        HarbourDto harbour = homePortId != null
                ? masterDataClient.getHarbourById(homePortId)
                : masterDataClient.findHarbourByName(homePortName.trim());

        // 2. "Today" = the calendar day in the business timezone, not the server's UTC day
        DayWindow window = currentDayWindow();

        // 3. Trips that arrived today or are ACTIVE & expected today from this port
        Pageable capped = PageUtils.cap(pageable);
        Pageable unsortedPageable = PageRequest.of(capped.getPageNumber(), capped.getPageSize());
        Sort.Order arrivalOrder = pageable.getSort().getOrderFor("arrivalAt");
        boolean descending = arrivalOrder != null && arrivalOrder.isDescending();
        Page<Trip> page = descending
                ? tripRepository.findLandingsOrderByTimeDesc(harbour.getId(), window.from(), window.to(),
                        LANDED_STATUSES, TripStatus.ACTIVE, unsortedPageable)
                : tripRepository.findLandingsOrderByTimeAsc(harbour.getId(), window.from(), window.to(),
                        LANDED_STATUSES, TripStatus.ACTIVE, unsortedPageable);

        // 4. Enrich: one Master-Data lookup per distinct vessel on this page (captain name is stored on the trip)
        Map<UUID, Optional<VesselDto>> vessels = new HashMap<>();
        for (Trip trip : page.getContent()) {
            vessels.computeIfAbsent(trip.getVesselId(), this::loadVessel);
        }

        PageResponse<LandingTripDto> landings = PageResponse.from(page, t -> LandingTripDto.builder()
                .tripId(t.getId())
                .tripNo(t.getTripNo())
                .status(t.getStatus())
                .vesselId(t.getVesselId())
                .vesselName(vessels.get(t.getVesselId()).map(VesselDto::getName).orElse(null))
                .registrationNo(vessels.get(t.getVesselId()).map(VesselDto::getRegistrationNo).orElse(null))
                .callSign(vessels.get(t.getVesselId()).map(VesselDto::getCallSign).orElse(null))
                .licenseNo(vessels.get(t.getVesselId()).map(VesselDto::getLicenseNo).orElse(null))
                .masterUserId(t.getMasterUserId())
                .captainName(t.getCaptainName())
                .departureAt(t.getDepartureAt())
                .arrivalAt(t.getArrivalAt())
                .expectedReturnAt(t.getExpectedReturnAt())
                .arrivalTime(formatArrivalTime(t))
                .arrivalStatus(resolveArrivalStatus(t))
                .build());

        return HomePortLandingResponse.builder()
                .homePortId(harbour.getId())
                .homePortName(harbour.getName())
                .homePortCode(harbour.getCode())
                .date(window.date())
                .timezone(timezone)
                .totalLandingsToday(page.getTotalElements())
                .landings(landings)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public TodayCountResponse getTodayCounts() {
        DayWindow window = currentDayWindow();
        long todaysLandings = tripRepository.countByStatusAndArrivalAtBetween(
                TripStatus.ARRIVED, window.from(), window.to());

        return TodayCountResponse.builder()
                .date(window.date())
                .todaysLandings(todaysLandings)
                .pendingWeighing(8)
                .completed(16)
                .pendingPurchase(5)
                .build();
    }

    private DayWindow currentDayWindow() {
        // "Today" = the calendar day in the business timezone, not the server's UTC day
        ZoneId zone = ZoneId.of(timezone);
        LocalDate today = LocalDate.now(clock.withZone(zone));
        OffsetDateTime from = today.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime to = today.plusDays(1).atStartOfDay(zone).toOffsetDateTime();
        return new DayWindow(today, from, to);
    }

    private String formatArrivalTime(Trip trip) {
        OffsetDateTime effective = trip.getArrivalAt() != null ? trip.getArrivalAt() : trip.getExpectedReturnAt();
        if (effective == null) {
            return null;
        }
        return effective.atZoneSameInstant(ZoneId.of(timezone)).format(ARRIVAL_TIME_FORMAT);
    }

    private ArrivalScheduleStatus resolveArrivalStatus(Trip trip) {
        if (trip.getStatus() == TripStatus.ACTIVE || trip.getArrivalAt() == null) {
            return ArrivalScheduleStatus.SCHEDULED;
        }
        if (trip.getExpectedReturnAt() != null && trip.getArrivalAt().isAfter(trip.getExpectedReturnAt())) {
            return ArrivalScheduleStatus.DELAYED;
        }
        return ArrivalScheduleStatus.ON_TIME;
    }

    private record DayWindow(LocalDate date, OffsetDateTime from, OffsetDateTime to) {
    }

    // A failed lookup must not break the count / list: the vessel fields just come back null.
    private Optional<VesselDto> loadVessel(UUID vesselId) {
        try {
            return Optional.ofNullable(masterDataClient.getVesselById(vesselId));
        } catch (Exception ex) {
            log.warn("Vessel {} could not be loaded from Master-Data: {}", vesselId, ex.getMessage());
            return Optional.empty();
        }
    }
}
