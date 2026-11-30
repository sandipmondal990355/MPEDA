package com.mpeda.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncResponse {
    private String clientTransactionId;
    private String deviceId;
    private int received;
    private int applied;
    private int duplicates;
    private int rejected;
    private List<SyncRecordResult> results;
}