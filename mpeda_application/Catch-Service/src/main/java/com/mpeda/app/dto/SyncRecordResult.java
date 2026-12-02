package com.mpeda.app.dto;

import com.mpeda.app.enums.SyncStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Schema(description = "Synchronization outcome for an individual offline catch record.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncRecordResult {
    @Schema(description = "Client transaction ID of the processed offline record", example = "TXN-TAB01-20260415-001")
    private String clientTransactionId;

    @Schema(
            description = "Sync outcome status for this record (APPLIED, DUPLICATE, REJECTED)",
            example = "APPLIED",
            implementation = SyncStatus.class
    )
    private SyncStatus status;

    @ArraySchema(
            arraySchema = @Schema(
                    description = "List of created or matched catch record UUIDs (empty if REJECTED)",
                    example = "[\"55555555-5555-5555-5555-555555555555\"]"
            ),
            schema = @Schema(
                    description = "Catch record UUID",
                    example = "55555555-5555-5555-5555-555555555555"
            )
    )
    private List<UUID> catchIds;

    @Schema(description = "Informational or error message (null on APPLIED, explanation on DUPLICATE/REJECTED)", example = "Already synchronized")
    private String message;
}
