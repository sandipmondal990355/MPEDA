package com.mpeda.app.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
public class OfflineSyncRequest {

    public OfflineSyncRequest() {
    }

    @NotBlank
    @Size(max = 100)
    private String clientTransactionId;

    @NotBlank
    @Size(max = 100)
    private String deviceId;

    @NotEmpty
    @Size(max = 500)
    private List<@Valid OfflineEventRequest> events;
}