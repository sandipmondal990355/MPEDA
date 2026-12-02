package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Classification category of the uploaded document (IDENTITY_DOCUMENTS, REGISTRATION_CERTIFICATE, OWNER_SIGNATURE, VESSEL_PHOTO)")
public enum DocumentCategory {
    IDENTITY_DOCUMENTS,
    REGISTRATION_CERTIFICATE,
    OWNER_SIGNATURE,
    VESSEL_PHOTO
}
