package com.mpeda.app.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mpeda.app.enums.DocumentCategory;
import com.mpeda.app.enums.DocumentStatus;
import com.mpeda.app.enums.ResourceType;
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
public class DocumentResponseDto {

    private UUID id;
    private String originalFileName;
    private String contentType;
    private Long fileSize;
    private String fileChecksum;
    private ResourceType resourceType;
    private String resourceId;
    private DocumentCategory documentCategory;
    private Integer currentVersion;
    private String uploadedBy;
    private DocumentStatus status;
    private String downloadUrl;
    private String viewUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
