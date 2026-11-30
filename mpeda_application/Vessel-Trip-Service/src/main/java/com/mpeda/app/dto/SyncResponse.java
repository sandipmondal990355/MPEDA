package com.mpeda.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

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

    private String clientTransactionId;
    private String deviceId;
    private int received;
    private int applied;
    private int duplicates;
    private int rejected;
    private List<SyncEventResult> results;
}