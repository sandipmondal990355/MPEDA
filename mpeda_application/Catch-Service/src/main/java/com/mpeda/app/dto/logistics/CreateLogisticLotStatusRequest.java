package com.mpeda.app.dto.logistics;

import com.mpeda.app.enums.LogisticsLotStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "Request payload to record per-lot acceptance status in logistic_lot_status.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateLogisticLotStatusRequest {

    @Schema(description = "* [REQUIRED] Logistics assignment UUID", example = "11111111-1111-1111-1111-111111111111", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "logisticId is required")
    private UUID logisticId;

    @ArraySchema(
            arraySchema = @Schema(description = "* [REQUIRED] Lots to record status for", requiredMode = Schema.RequiredMode.REQUIRED),
            schema = @Schema(implementation = LotStatusEntry.class)
    )
    @NotEmpty(message = "At least one lot entry is required")
    private List<@NotNull(message = "Lot entry cannot be null") @Valid LotStatusEntry> lots;

    @Schema(description = "Per-lot acceptance entry")
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LotStatusEntry {

        @Schema(description = "* [REQUIRED] Catch lot ID belonging to the logistics record", example = "LOT-20261209-301DA56D", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "lotId is required")
        private String lotId;

        @Schema(description = "[OPTIONAL] Accepted quantity (KG)", example = "250.500")
        @DecimalMin(value = "0.0", inclusive = true, message = "acceptedQuantity must be >= 0")
        private BigDecimal acceptedQuantity;

        @Schema(description = "[OPTIONAL] Lot acceptance status (EXPORTER_ACCEPTED or AGENT_ACCEPTED; defaults to EXPORTER_ACCEPTED)", example = "EXPORTER_ACCEPTED", implementation = LogisticsLotStatus.class)
        private LogisticsLotStatus status;

        @Schema(description = "[OPTIONAL] Accepted timestamp (defaults to current UTC time when EXPORTER_ACCEPTED)", example = "2026-12-30T08:30:00Z")
        private OffsetDateTime acceptedAt;

        @Schema(description = "[OPTIONAL] Approved timestamp (defaults to current UTC time when AGENT_ACCEPTED; null for EXPORTER_ACCEPTED)", example = "2026-12-30T09:00:00Z")
        private OffsetDateTime approvedAt;
    }
}
