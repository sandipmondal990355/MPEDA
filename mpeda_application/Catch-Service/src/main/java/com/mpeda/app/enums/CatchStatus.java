package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        description = "Lifecycle status of a catch record: DRAFT (editable), SUBMITTED (eligible for landing), VALIDATED (verified by officer), ALLOCATED (assigned to lots), CLOSED (finalized), REJECTED (invalidated).",
        enumAsRef = true
)
public enum CatchStatus { DRAFT, SUBMITTED, VALIDATED, ALLOCATED, CLOSED, REJECTED }
