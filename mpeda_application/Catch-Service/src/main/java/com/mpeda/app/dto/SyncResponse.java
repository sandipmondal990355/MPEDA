package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "Batch offline catch synchronization summary and per-record results.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncResponse {
    @Schema(description = "Batch-level client transaction ID echoed from the request", example = "BATCH-TAB01-20260415-001")
    private String clientTransactionId;

    @Schema(description = "Device identifier echoed from the request", example = "VESSEL-TAB-IND-KL-042")
    private String deviceId;

    @Schema(description = "Total number of records received in the batch", example = "3")
    private int received;

    @Schema(description = "Number of records newly persisted", example = "2")
    private int applied;

    @Schema(description = "Number of records skipped as already synchronized idempotent duplicates", example = "1")
    private int duplicates;

    @Schema(description = "Number of records rejected due to missing key or validation errors", example = "0")
    private int rejected;

    @ArraySchema(
            arraySchema = @Schema(description = "Ordered per-record synchronization results"),
            schema = @Schema(implementation = SyncRecordResult.class)
    )
    private List<SyncRecordResult> results;
}