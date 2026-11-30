package com.mpeda.app.mapper;


import com.mpeda.app.dto.TripResponse;
import com.mpeda.app.entity.Trip;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class TripMapper {

    public TripResponse toResponse(Trip trip) {
        return TripResponse.builder()
                .id(trip.getId())
                .tripNo(trip.getTripNo())
                .vesselId(trip.getVesselId())
                .masterUserId(trip.getMasterUserId())
                .captainName(trip.getCaptainName())
                .departurePortId(trip.getDeparturePortId())
                .departureAt(trip.getDepartureAt())
                .departureTime(trip.getDepartureTime())
                .expectedReturnAt(trip.getExpectedReturnAt())
                .arrivalAt(trip.getArrivalAt())
                .crewMemberSize(trip.getCrewMemberSize())
                .status(trip.getStatus())
                .fishingAreaCode(trip.getFishingAreaCode())
                .createdAt(trip.getCreatedAt())
                .updatedAt(trip.getUpdatedAt())
                .build();
    }

    public TripResponse toResponse(Trip trip, Map<String, Object> startedPayload,
                                   Map<String, Object> completedPayload) {
        TripResponse response = toResponse(trip);
        if (startedPayload != null) {
            response.setDepartureLatitude(decimal(startedPayload.get("latitude")));
            response.setDepartureLongitude(decimal(startedPayload.get("longitude")));
        }
        if (completedPayload != null) {
            response.setArrivalLatitude(decimal(completedPayload.get("latitude")));
            response.setArrivalLongitude(decimal(completedPayload.get("longitude")));
        }
        return response;
    }

    // JSON numbers come back as Integer/Double/BigDecimal depending on the mapper, so go through String.
    private static BigDecimal decimal(Object value) {
        return value == null ? null : new BigDecimal(String.valueOf(value));
    }
}