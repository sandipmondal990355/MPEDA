package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Verification token lifecycle statuses.
 */
@Schema(description = "Verification token lifecycle statuses (VERIFIED, CONSUMED, EXPIRED)")
public enum TokenStatus {
    VERIFIED,
    CONSUMED,
    EXPIRED
}
