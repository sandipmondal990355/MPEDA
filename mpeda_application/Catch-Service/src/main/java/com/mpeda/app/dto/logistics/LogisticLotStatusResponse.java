package com.mpeda.app.dto.logistics;

import com.mpeda.app.enums.LogisticsLotStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Persisted per-lot logistics status record.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogisticLotStatusResponse {

    @Schema(description = "Unique logistic_lot_status UUID")
    private UUID id;

    @Schema(description = "Logistics assignment UUID")
    private UUID logisticId;

    @Schema(description = "Exporter UUID")
    private UUID exporterId;

    @Schema(description = "Agent UUID")
    private UUID agentId;

    @Schema(description = "Catch lot ID")
    private String lotId;

    @Schema(description = "Accepted quantity (KG)")
    private BigDecimal acceptedQuantity;

    @Schema(description = "Accepted timestamp")
    private OffsetDateTime acceptedAt;

    @Schema(description = "Approved timestamp")
    private OffsetDateTime approvedAt;

    @Schema(description = "Lot status", implementation = LogisticsLotStatus.class)
    private LogisticsLotStatus status;

    @Schema(description = "Last update timestamp")
    private OffsetDateTime updatedAt;
}
