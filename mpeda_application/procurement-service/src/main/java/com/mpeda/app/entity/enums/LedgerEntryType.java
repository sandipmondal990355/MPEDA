package com.mpeda.app.entity.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Immutable quantity ledger movement type: RESERVE (hold available quantity), RELEASE (return reserved quantity), CONFIRM (commit reserved to allocated), ADJUST (initial balance or manual adjustment)")
public enum LedgerEntryType {
    RESERVE,
    RELEASE,
    CONFIRM,
    ADJUST
}
