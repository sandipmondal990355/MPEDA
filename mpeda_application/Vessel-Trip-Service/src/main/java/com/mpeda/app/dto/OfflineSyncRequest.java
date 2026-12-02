package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "Batch request payload for synchronizing queued offline trip events from a mobile/vessel device")
@Data
public class OfflineSyncRequest {

    public OfflineSyncRequest() {
    }

    @Schema(
            description = "* [REQUIRED] Client-generated batch transaction identifier (max 100 chars)",
            example = "batch-dev01-20261015-01",
            requiredMode = Schema.RequiredMode.REQUIRED,
            maxLength = 100
    )
    @NotBlank
    @Size(max = 100)
    private String clientTransactionId;

    @Schema(
            description = "* [REQUIRED] Unique identifier of the syncing mobile/tablet device (max 100 chars)",
            example = "android-tablet-kl07-0042",
            requiredMode = Schema.RequiredMode.REQUIRED,
            maxLength = 100
    )
    @NotBlank
    @Size(max = 100)
    private String deviceId;

    @ArraySchema(
            arraySchema = @Schema(
                    description = "* [REQUIRED] Non-empty list of offline events to process (1 to 500 events per batch)",
                    requiredMode = Schema.RequiredMode.REQUIRED
            ),
            schema = @Schema(implementation = OfflineEventRequest.class)
    )
    @NotEmpty
    @Size(max = 500)
    private List<@Valid OfflineEventRequest> events;
}