package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.LedgerEntryType;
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
@Schema(description = "Immutable quantity ledger audit entry details")
public class QuantityLedgerResponse {

    @Schema(description = "Ledger entry UUID", example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    private UUID id;

    @Schema(description = "Source catch lot UUID", example = "33333333-3333-3333-3333-333333333333")
    private UUID sourceLotId;

    @Schema(description = "Associated allocation UUID (null for initial balance ADJUST entries)", example = "55555555-5555-5555-5555-555555555555")
    private UUID allocationId;

    @Schema(description = "Ledger movement entry type (RESERVE, RELEASE, CONFIRM, ADJUST)", example = "RESERVE")
    private LedgerEntryType entryType;

    @Schema(description = "Quantity moved in this transaction", example = "100.000")
    private BigDecimal quantity;

    @Schema(description = "Available balance remaining after this transaction", example = "900.000")
    private BigDecimal balanceAfter;

    @Schema(description = "Ledger transaction timestamp", example = "2026-06-15T10:30:00Z")
    private OffsetDateTime createdAt;
}
