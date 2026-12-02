package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Schema(description = "Per-event synchronization result returned within SyncResponse")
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

    @Schema(description = "Client transaction ID of the processed event", example = "evt-dev01-20261015-0001")
    private String clientTransactionId;
    @Schema(description = "Processing outcome (APPLIED, DUPLICATE, REJECTED)", example = "APPLIED")
    private SyncStatus status;
    @Schema(description = "Persisted server event UUID (present for APPLIED and DUPLICATE)", example = "d4e5f6a7-1234-4bcd-8ef0-abcdef123456")
    private UUID eventId;
    @Schema(description = "Informational or rejection reason message (present for DUPLICATE or REJECTED)", example = "Already synchronized")
    private String message;
}