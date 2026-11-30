package com.mpeda.app.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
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
public class DocumentVersionResponseDto {
    private UUID id;
    private UUID documentId;
    private Integer versionNumber;
    private String originalFileName;
    private String contentType;
    private Long fileSize;
    private String fileChecksum;
    private String s3VersionId;
    private String uploadedBy;
    private String remarks;
    private String downloadUrl;
    private LocalDateTime createdAt;
}
