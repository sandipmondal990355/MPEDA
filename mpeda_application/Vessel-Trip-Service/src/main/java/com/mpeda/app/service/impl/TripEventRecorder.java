package com.mpeda.app.service.impl;

import com.mpeda.app.entity.Trip;
import com.mpeda.app.entity.TripEvent;
import com.mpeda.app.repository.TripEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/** Writes lifecycle events. Payload values must be JSON-friendly (dates as ISO strings). */
@Component
class TripEventRecorder {

    private final TripEventRepository repository;

    public TripEventRecorder(TripEventRepository repository) {
        this.repository = repository;
    }

    void record(Trip trip, String eventType, UUID actorUserId, Map<String, Object> payload) {
        TripEvent event = new TripEvent();
        event.setTrip(trip);
        event.setEventType(eventType);
        event.setEventAt(OffsetDateTime.now());
        event.setActorUserId(actorUserId);
        event.setPayloadJson(payload);
        repository.save(event);
    }
}