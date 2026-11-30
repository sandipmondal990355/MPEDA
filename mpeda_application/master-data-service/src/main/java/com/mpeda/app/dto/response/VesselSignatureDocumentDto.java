package com.mpeda.app.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Signature document of a vessel, fetched from Document-Service (resourceId = vesselId).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VesselSignatureDocumentDto {
    private UUID documentId;
    private String originalFileName;
    private String contentType;
    private String documentCategory;
    /** Pre-signed URL to view the document inline. */
    private String viewUrl;
    /** Pre-signed URL to download the document. */
    private String downloadUrl;
}
