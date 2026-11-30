package com.mpeda.app.service.impl;

import com.mpeda.app.client.IdentityClient;
import com.mpeda.app.client.MasterDataClient;
import com.mpeda.app.dto.HomePortLandingResponse;
import com.mpeda.app.dto.LandingTripDto;
import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.client.HarbourDto;
import com.mpeda.app.dto.client.IdentityUserDto;
import com.mpeda.app.dto.client.VesselDto;
import com.mpeda.app.entity.Trip;
import com.mpeda.app.enums.TripStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.repository.TripRepository;
import com.mpeda.app.service.LandingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;

@Slf4j
@Service
public class LandingServiceImpl implements LandingService {

    /** A trip has "landed" once arrival is recorded; cancelled/active trips never count. */
    private static final List<TripStatus> LANDED_STATUSES = List.of(TripStatus.ARRIVED, TripStatus.CLOSED);

    private final TripRepository tripRepository;
    private final MasterDataClient masterDataClient;
    private final IdentityClient identityClient;
    private final String timezone;

    public LandingServiceImpl(TripRepository tripRepository,
                              MasterDataClient masterDataClient,
                              IdentityClient identityClient,
                              @Value("${app.timezone:Asia/Kolkata}") String timezone) {
        this.tripRepository = tripRepository;
        this.masterDataClient = masterDataClient;
        this.identityClient = identityClient;
        this.timezone = timezone;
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
        ZoneId zone = ZoneId.of(timezone);
        LocalDate today = LocalDate.now(zone);
        OffsetDateTime from = today.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime to = today.plusDays(1).atStartOfDay(zone).toOffsetDateTime();

        // 3. Trips that arrived today from this port (total count comes from the same query)
        Page<Trip> page = tripRepository.findLandings(harbour.getId(), from, to, LANDED_STATUSES,
                PageUtils.cap(pageable));

        // 4. Enrich: one lookup per distinct vessel / master user on this page
        Map<UUID, Optional<VesselDto>> vessels = new HashMap<>();
        Map<UUID, Optional<String>> masterNames = new HashMap<>();
        for (Trip trip : page.getContent()) {
            vessels.computeIfAbsent(trip.getVesselId(), this::loadVessel);
            if (trip.getMasterUserId() != null) {
                masterNames.computeIfAbsent(trip.getMasterUserId(), this::loadMasterName);
            }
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
                .masterName(t.getMasterUserId() == null ? null
                        : masterNames.get(t.getMasterUserId()).orElse(null))
                .departureAt(t.getDepartureAt())
                .arrivalAt(t.getArrivalAt())
                .expectedReturnAt(t.getExpectedReturnAt())
                .build());

        return HomePortLandingResponse.builder()
                .homePortId(harbour.getId())
                .homePortName(harbour.getName())
                .homePortCode(harbour.getCode())
                .date(today)
                .timezone(timezone)
                .totalLandingsToday(page.getTotalElements())
                .landings(landings)
                .build();
    }

    // A failed lookup must not break the count / list: the name just comes back null.
    private Optional<VesselDto> loadVessel(UUID vesselId) {
        try {
            return Optional.ofNullable(masterDataClient.getVesselById(vesselId));
        } catch (Exception ex) {
            log.warn("Vessel {} could not be loaded from Master-Data: {}", vesselId, ex.getMessage());
            return Optional.empty();
        }
    }

    private Optional<String> loadMasterName(UUID userId) {
        try {
            IdentityUserDto user = identityClient.getUserById(userId);
            if (user == null) {
                return Optional.empty();
            }
            if (user.getFullName() != null && !user.getFullName().isBlank()) {
                return Optional.of(user.getFullName());
            }
            String name = String.join(" ",
                    nullToEmpty(user.getFirstName()), nullToEmpty(user.getMiddleName()), nullToEmpty(user.getLastName()))
                    .replaceAll("\\s+", " ").trim();
            return name.isEmpty() ? Optional.empty() : Optional.of(name);
        } catch (Exception ex) {
            log.warn("User {} could not be loaded from Identity: {}", userId, ex.getMessage());
            return Optional.empty();
        }
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
