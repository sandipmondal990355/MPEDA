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
@Schema(description = "Catch lot quantity allocation details")
public class AllocationResponse {

    @Schema(description = "Unique allocation UUID", example = "55555555-5555-5555-5555-555555555555")
    private UUID id;

    @Schema(description = "Source catch lot UUID", example = "33333333-3333-3333-3333-333333333333")
    private UUID sourceLotId;

    @Schema(description = "Buyer / exporter stakeholder UUID", example = "22222222-2222-2222-2222-222222222222")
    private UUID buyerId;

    @Schema(description = "Allocated quantity", example = "100.000")
    private BigDecimal quantity;

    @Schema(description = "Unit of measurement", example = "KG")
    private String unit;

    @Schema(description = "Allocation lifecycle status (RESERVED, CONFIRMED, RELEASED)", example = "RESERVED")
    private AllocationStatus status;

    @Schema(description = "Client-supplied idempotency key", example = "res-lot3333-20260615-001")
    private String idempotencyKey;

    @Schema(description = "Allocation creation timestamp", example = "2026-06-15T10:30:00Z")
    private OffsetDateTime createdAt;
}
