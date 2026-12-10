package com.mpeda.app.dto.procurement;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "Result of cancelling a reserved procurement, recording the cancellation in procurement_cancellations and rolling back weights to the previous state.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancelProcurementResponse {

    @Schema(description = "UUID of the cancelled procurement record", example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    private UUID procurementId;

    @Schema(description = "Cancellation status stored in procurement_cancellations", example = "CANCELLED")
    private String status;

    @Schema(description = "Reason recorded for cancellation", example = "Buyer cancelled reservation before lot confirmation")
    private String cancelledReason;

    @ArraySchema(
            arraySchema = @Schema(description = "List of reasons stored in procurement_cancellations"),
            schema = @Schema(description = "Reason item", example = "Moisture / ice loss")
    )
    private List<String> reasons;

    @Schema(description = "Timestamp when the cancellation was recorded", example = "2026-12-08T11:30:00Z")
    private OffsetDateTime cancelledAt;

    @Schema(description = "UUID of the source catch record", example = "d68f25c6-db81-4c23-85c2-505021a25863")
    private UUID catchId;

    @Schema(description = "UUID of the fishing vessel", example = "33333333-3333-3333-3333-333333333333")
    private UUID vesselId;

    @Schema(description = "UUID of the fishing trip", example = "94db4b53-628e-4340-bcd4-c028b053daef")
    private UUID tripId;

    @Schema(description = "Optional UUID of the captain", example = "44444444-4444-4444-4444-444444444444")
    private UUID captainId;

    @Schema(description = "UUID of the stakeholder who cancelled the procurement (null on automatic expiry)")
    private UUID canceledBy;

    @Schema(description = "UUID of the previous confirmed procurement on this catch if one exists, otherwise null", example = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb")
    private UUID previousProcurementId;

    @Schema(description = "Estimated weight by captain after rollback (KG)", example = "1000.000")
    private BigDecimal estimatedWeightByCaptain;

    @Schema(description = "Rolled-back actual weight from the previous confirmed procurement, or 0.000 if none", example = "200.000")
    private BigDecimal actualWeight;

    @Schema(description = "Rolled-back weight variance from the previous confirmed procurement, or 0.000 if none", example = "-800.000")
    private BigDecimal variance;

    @Schema(description = "Rolled-back available quantity remaining on the catch (KG)", example = "800.000")
    private BigDecimal availableQuantity;
}
