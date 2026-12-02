package com.mpeda.app.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mpeda.app.enums.DocumentCategory;
import com.mpeda.app.enums.DocumentStatus;
import com.mpeda.app.enums.ResourceType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Document metadata and pre-signed AWS S3 access URLs response payload")
public class DocumentResponseDto {

    @Schema(description = "Unique document identifier (UUID)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID id;

    @Schema(description = "Sanitized original uploaded filename", example = "vessel_rc_2026.pdf")
    private String originalFileName;

    @Schema(description = "MIME content type of the uploaded file", example = "application/pdf")
    private String contentType;

    @Schema(description = "File size in bytes", example = "245760")
    private Long fileSize;

    @Schema(description = "AWS S3 ETag / checksum of the stored object", example = "\"9b2cf535f27731c974343645a3985328\"")
    private String fileChecksum;

    @Schema(description = "Associated resource/module type (IDENTITY_SERVICE, VESSEL_SERVICE, CATCH_SERVICE, LOGISTICS_SERVICE, MASTER_DATA_SERVICE)", example = "VESSEL_SERVICE")
    private ResourceType resourceType;

    @Schema(description = "Unique identifier of the linked resource", example = "VES_1001")
    private String resourceId;

    @Schema(description = "Document classification category (IDENTITY_DOCUMENTS, REGISTRATION_CERTIFICATE, OWNER_SIGNATURE, VESSEL_PHOTO)", example = "REGISTRATION_CERTIFICATE")
    private DocumentCategory documentCategory;

    @Schema(description = "Current active version number", example = "1")
    private Integer currentVersion;

    @Schema(description = "User ID of the stakeholder who uploaded the document", example = "VO-2026-00001")
    private String uploadedBy;

    @Schema(description = "Current lifecycle status of the document (ACTIVE, DELETED, ARCHIVED)", example = "ACTIVE")
    private DocumentStatus status;

    @Schema(description = "Short-lived AWS S3 pre-signed URL for downloading the file as an attachment", example = "https://mpeda-documents.s3.ap-south-1.amazonaws.com/VESSEL_SERVICE/doc.pdf?X-Amz-Signature=...")
    private String downloadUrl;

    @Schema(description = "Short-lived AWS S3 pre-signed URL for inline browser viewing", example = "https://mpeda-documents.s3.ap-south-1.amazonaws.com/VESSEL_SERVICE/doc.pdf?X-Amz-Signature=...")
    private String viewUrl;

    @Schema(description = "Timestamp when the document was first uploaded", example = "2026-04-10T10:15:30")
    private LocalDateTime createdAt;

    @Schema(description = "Timestamp when the document metadata or version was last updated", example = "2026-04-10T10:15:30")
    private LocalDateTime updatedAt;
}
