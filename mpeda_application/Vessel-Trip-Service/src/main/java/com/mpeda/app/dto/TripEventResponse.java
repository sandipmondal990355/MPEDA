package com.mpeda.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
public class TripEventResponse {

    public TripEventResponse() {
    }

    public TripEventResponse(UUID id, UUID tripId, String eventType, OffsetDateTime eventAt, UUID actorUserId, Map<String, Object> payload, String clientTransactionId) {
        this.id = id;
        this.tripId = tripId;
        this.eventType = eventType;
        this.eventAt = eventAt;
        this.actorUserId = actorUserId;
        this.payload = payload;
        this.clientTransactionId = clientTransactionId;
    }

    private UUID id;
    private UUID tripId;
    private String eventType;
    private OffsetDateTime eventAt;
    private UUID actorUserId;
    private Map<String, Object> payload;
    private String clientTransactionId;
}