package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.AllocationStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Allocation details")
public class AllocationResponse {

    @Schema(description = "Allocation ID")
    private UUID id;

    @Schema(description = "Source catch lot ID")
    private UUID sourceLotId;

    @Schema(description = "Buyer reference UUID")
    private UUID buyerId;

    @Schema(description = "Allocated quantity")
    private BigDecimal quantity;

    @Schema(description = "Quantity unit")
    private String unit;

    @Schema(description = "Allocation status")
    private AllocationStatus status;

    @Schema(description = "Client idempotency key")
    private String idempotencyKey;

    @Schema(description = "Created timestamp")
    private OffsetDateTime createdAt;
}
