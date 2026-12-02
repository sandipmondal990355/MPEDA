package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Document of a vessel, fetched from Document-Service (resourceId = vesselId).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Vessel or owner document metadata and pre-signed URLs fetched from Document-Service")
public class VesselDocumentDto {
    @Schema(description = "Unique identifier of the document", example = "1ea85f64-5717-4562-b3fc-2c963f66afa1")
    private UUID documentId;

    @Schema(description = "Original uploaded file name", example = "owner_signature.png")
    private String originalFileName;

    @Schema(description = "MIME content type of the document", example = "image/png")
    private String contentType;

    @Schema(description = "Document category in Document-Service", example = "OWNER_SIGNATURE")
    private String documentCategory;

    /** Pre-signed URL to view the document inline. */
    @Schema(description = "Pre-signed URL to view the document inline", example = "https://storage.example.com/view/owner_signature.png?token=...")
    private String viewUrl;

    /** Pre-signed URL to download the document. */
    @Schema(description = "Pre-signed URL to download the document", example = "https://storage.example.com/download/owner_signature.png?token=...")
    private String downloadUrl;
}
