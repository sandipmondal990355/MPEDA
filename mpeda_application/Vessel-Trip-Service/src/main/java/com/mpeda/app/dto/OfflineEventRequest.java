package com.mpeda.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Data
public class OfflineEventRequest {

    public OfflineEventRequest() {
    }

    @NotBlank
    @Size(max = 100)
    private String clientTransactionId;

    @NotNull
    private UUID tripId;

    @NotBlank
    @Size(max = 50)
    private String eventType;

    @NotNull
    private OffsetDateTime eventAt;

    private UUID actorUserId;

    private Map<String, Object> payload;
}