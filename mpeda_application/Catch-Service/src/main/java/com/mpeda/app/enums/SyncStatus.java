package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        description = "Per-record processing status for offline batch catch sync: APPLIED (created and persisted), DUPLICATE (already synchronized via clientTransactionId), REJECTED (failed validation or missing clientTransactionId).",
        enumAsRef = true
)
public enum SyncStatus { APPLIED, DUPLICATE, REJECTED }