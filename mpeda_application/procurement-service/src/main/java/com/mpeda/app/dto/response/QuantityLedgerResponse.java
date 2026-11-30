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
@Schema(description = "Quantity ledger entry details")
public class QuantityLedgerResponse {

    @Schema(description = "Ledger record ID")
    private UUID id;

    @Schema(description = "Source lot reference ID")
    private UUID sourceLotId;

    @Schema(description = "Associated allocation ID if applicable")
    private UUID allocationId;

    @Schema(description = "Ledger movement entry type")
    private LedgerEntryType entryType;

    @Schema(description = "Quantity moved")
    private BigDecimal quantity;

    @Schema(description = "Available balance remaining after this transaction")
    private BigDecimal balanceAfter;

    @Schema(description = "Transaction timestamp")
    private OffsetDateTime createdAt;
}
