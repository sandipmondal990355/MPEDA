package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Lifecycle status of the document record (ACTIVE, DELETED, ARCHIVED)")
public enum DocumentStatus {
    ACTIVE,
    DELETED,
    ARCHIVED
}
