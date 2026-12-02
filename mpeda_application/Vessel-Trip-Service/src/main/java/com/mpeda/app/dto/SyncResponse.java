package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "Batch synchronization summary and per-event processing outcomes")
@Data
@Builder
public class SyncResponse {

    public SyncResponse() {
    }

    public SyncResponse(String clientTransactionId, String deviceId, int received, int applied, int duplicates, int rejected, List<SyncEventResult> results) {
        this.clientTransactionId = clientTransactionId;
        this.deviceId = deviceId;
        this.received = received;
        this.applied = applied;
        this.duplicates = duplicates;
        this.rejected = rejected;
        this.results = results;
    }

    @Schema(description = "Echoed batch client transaction ID", example = "batch-dev01-20261015-01")
    private String clientTransactionId;
    @Schema(description = "Echoed syncing device ID", example = "android-tablet-kl07-0042")
    private String deviceId;
    @Schema(description = "Total number of events received in the batch", example = "3")
    private int received;
    @Schema(description = "Count of newly persisted events", example = "2")
    private int applied;
    @Schema(description = "Count of idempotently skipped duplicate events", example = "1")
    private int duplicates;
    @Schema(description = "Count of rejected events (unknown trip or trip CLOSED/CANCELLED)", example = "0")
    private int rejected;
    @ArraySchema(
            arraySchema = @Schema(description = "Detailed outcome for each event in request order"),
            schema = @Schema(implementation = SyncEventResult.class)
    )
    private List<SyncEventResult> results;
}