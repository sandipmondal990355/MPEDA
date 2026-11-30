package com.mpeda.app.dto;

import com.mpeda.app.enums.SyncStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncRecordResult {
    private String clientTransactionId;
    private SyncStatus status;
    private List<UUID> catchIds;
    private String message;
}
