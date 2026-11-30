package com.mpeda.app.service;

import com.mpeda.app.dto.*;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface TripService {

//    TripResponse createTrip(CreateTripRequest request);

    PageResponse<TripResponse> searchTrips(TripSearchCriteria criteria, Pageable pageable);

    TripResponse getTrip(UUID tripId);

//    TripResponse updateTrip(UUID tripId, UpdateTripRequest request);

    TripResponse startTrip(StartTripRequest request);
    TripResponse recordArrival(UUID tripId, RecordArrivalRequest request);
}