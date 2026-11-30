package com.mpeda.app.mapper;

import com.mpeda.app.dto.OfflineEventRequest;
import com.mpeda.app.dto.TripEventResponse;
import com.mpeda.app.entity.Trip;
import com.mpeda.app.entity.TripEvent;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class TripEventMapper {

    /** Builds an event entity from an offline-sync item, tagging the payload with device and batch ids. */
    public TripEvent toEntity(OfflineEventRequest request, Trip trip, String deviceId, String batchId) {
        Map<String, Object> payload = new HashMap<>();
        if (request.getPayload() != null) {
            payload.putAll(request.getPayload());
        }
        payload.put("deviceId", deviceId);
        payload.put("syncBatchId", batchId);

        TripEvent event = new TripEvent();
        event.setTrip(trip);
        event.setEventType(request.getEventType().trim().toUpperCase());
        event.setEventAt(request.getEventAt());
        event.setActorUserId(request.getActorUserId());
        event.setPayloadJson(payload);
        event.setClientTransactionId(request.getClientTransactionId());
        return event;
    }

    public TripEventResponse toResponse(TripEvent event) {
        return TripEventResponse.builder()
                .id(event.getId())
                .tripId(event.getTrip().getId())
                .eventType(event.getEventType())
                .eventAt(event.getEventAt())
                .actorUserId(event.getActorUserId())
                .payload(event.getPayloadJson())
                .clientTransactionId(event.getClientTransactionId())
                .build();
    }
}