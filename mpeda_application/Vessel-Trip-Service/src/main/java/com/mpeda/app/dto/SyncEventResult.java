package com.mpeda.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
public class SyncEventResult {

    public SyncEventResult() {
    }

    public SyncEventResult(String clientTransactionId, SyncStatus status, UUID eventId, String message) {
        this.clientTransactionId = clientTransactionId;
        this.status = status;
        this.eventId = eventId;
        this.message = message;
    }

    private String clientTransactionId;
    private SyncStatus status;
    private UUID eventId;
    private String message;
}