package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        description = "Lifecycle status of a commercial lot: CREATED (editable/deletable; transitions to AVAILABLE or CLOSED), AVAILABLE (ready for downstream trading; transitions to CLOSED), PARTIALLY_ALLOCATED, FULLY_ALLOCATED, CLOSED (finalized).",
        enumAsRef = true
)
public enum LotStatus { CREATED, AVAILABLE, PARTIALLY_ALLOCATED, FULLY_ALLOCATED, CLOSED }
