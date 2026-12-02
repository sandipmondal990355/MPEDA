package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Outcome status for an individual offline sync event: APPLIED (persisted), DUPLICATE (already synchronized), REJECTED (trip missing or closed/cancelled)")
public enum SyncStatus { APPLIED, DUPLICATE, REJECTED }