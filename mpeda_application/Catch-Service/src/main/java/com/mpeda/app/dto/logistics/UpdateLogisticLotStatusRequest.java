package com.mpeda.app.dto.logistics;

import com.mpeda.app.enums.LogisticsLotStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Schema(description = "Request payload to update the status of a logistic_lot_status record.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateLogisticLotStatusRequest {

    @Schema(description = "* [REQUIRED] New lot status (EXPORTER_ACCEPTED or AGENT_ACCEPTED)", example = "AGENT_ACCEPTED", implementation = LogisticsLotStatus.class, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "status is required")
    private LogisticsLotStatus status;

    @Schema(description = "[OPTIONAL] Accepted timestamp (used when status is EXPORTER_ACCEPTED; defaults to current UTC time if not already set)", example = "2026-12-30T08:30:00Z")
    private OffsetDateTime acceptedAt;

    @Schema(description = "[OPTIONAL] Approved timestamp (used when status is AGENT_ACCEPTED; defaults to current UTC time)", example = "2026-12-30T09:00:00Z")
    private OffsetDateTime approvedAt;
}
