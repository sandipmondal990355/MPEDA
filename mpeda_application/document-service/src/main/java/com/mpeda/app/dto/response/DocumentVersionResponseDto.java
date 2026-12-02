package com.mpeda.app.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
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
@Schema(description = "Historical document version audit trail response payload")
public class DocumentVersionResponseDto {

    @Schema(description = "Unique document version record identifier (UUID)", example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
    private UUID id;

    @Schema(description = "Parent document UUID", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID documentId;

    @Schema(description = "Sequential version number (1, 2, 3...)", example = "2")
    private Integer versionNumber;

    @Schema(description = "Sanitized original filename for this version", example = "vessel_rc_renewed_2026.pdf")
    private String originalFileName;

    @Schema(description = "MIME content type of this version", example = "application/pdf")
    private String contentType;

    @Schema(description = "File size in bytes for this version", example = "261120")
    private Long fileSize;

    @Schema(description = "AWS S3 ETag / checksum for this version", example = "\"5d41402abc4b2a76b9719d911017c592\"")
    private String fileChecksum;

    @Schema(description = "AWS S3 object version ID (when bucket versioning is enabled)", example = "3/L4kqtJlcpXroDTDmJ+rmSpXd3dIbrHY")
    private String s3VersionId;

    @Schema(description = "User ID of the stakeholder who uploaded this version", example = "VO-2026-00001")
    private String uploadedBy;

    @Schema(description = "Upload or renewal remarks for this version", example = "Annual renewal for 2026")
    private String remarks;

    @Schema(description = "Short-lived AWS S3 pre-signed URL for downloading this specific version", example = "https://mpeda-documents.s3.ap-south-1.amazonaws.com/VESSEL_SERVICE/doc.pdf?versionId=...")
    private String downloadUrl;

    @Schema(description = "Timestamp when this version was uploaded", example = "2026-04-10T11:30:00")
    private LocalDateTime createdAt;
}
