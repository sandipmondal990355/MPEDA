package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        description = "Lifecycle status of a landing event: OPEN (items can be added/removed and metadata edited), CLOSED (finalized with at least one item), REJECTED (cancelled/invalidated; lots cannot be created).",
        enumAsRef = true
)
public enum LandingStatus { OPEN, CLOSED, REJECTED }
