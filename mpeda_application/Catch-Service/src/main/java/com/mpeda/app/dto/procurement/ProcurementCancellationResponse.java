package com.mpeda.app.dto.procurement;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Archived cancellation entry from procurement_cancellations.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcurementCancellationResponse {

    @Schema(description = "Unique cancellation record UUID")
    private UUID id;

    @Schema(description = "Cancelled procurement UUID")
    private UUID procurementId;

    @Schema(description = "Cancellation status", example = "CANCELLED")
    private String status;

    @Schema(description = "Reason for cancellation or lock expiry", example = "30-minute reservation lock expired")
    private String cancelledReason;

    @Schema(description = "Timestamp when cancelled")
    private OffsetDateTime cancelledAt;
}
