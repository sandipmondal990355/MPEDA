package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload specifying the date-time window for reconciling local submission statuses against external MPEDA status history")
public class ReconciliationRequest {

    @Schema(
            description = "* [REQUIRED] Start of the reconciliation window (ISO-8601 offset date-time; must not be after dateTo)",
            example = "2026-04-01T00:00:00Z",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private OffsetDateTime dateFrom;

    @Schema(
            description = "* [REQUIRED] End of the reconciliation window (ISO-8601 offset date-time; must not be before dateFrom)",
            example = "2026-04-30T23:59:59Z",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private OffsetDateTime dateTo;
}