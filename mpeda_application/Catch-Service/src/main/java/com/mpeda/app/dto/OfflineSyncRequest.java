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

@Schema(description = "Batch offline catch synchronization payload sent by mobile/tablet devices upon regaining connectivity.")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OfflineSyncRequest {
    @Schema(
            description = "* [REQUIRED] Batch-level client transaction identifier for tracking the sync request (max 100 chars)",
            example = "BATCH-TAB01-20260415-001",
            maxLength = 100,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank
    @Size(max = 100)
    private String clientTransactionId;

    @Schema(
            description = "* [REQUIRED] Unique device identifier that recorded the offline catches (max 100 chars)",
            example = "VESSEL-TAB-IND-KL-042",
            maxLength = 100,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank @Size(max = 100)
    private String deviceId;

    /** Each record has the same shape as POST /api/v1/catches. */
    @ArraySchema(
            arraySchema = @Schema(
                    description = "* [REQUIRED] List of offline catch records to synchronize (1 to 200 records). Each record must include a non-blank clientTransactionId for per-record idempotency.",
                    requiredMode = Schema.RequiredMode.REQUIRED
            ),
            schema = @Schema(implementation = CreateCatchRequest.class)
    )
    @NotEmpty
    @Size(max = 200)
    private List<@Valid CreateCatchRequest> records;
}