package com.mpeda.app.dto.request;

import com.mpeda.app.enums.DocumentCategory;
import com.mpeda.app.enums.ResourceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentUploadRequestDto {

    @NotNull(message = "Resource type is required")
    private ResourceType resourceType;

    @NotBlank(message = "Resource ID is required")
    private String resourceId;

    @NotNull(message = "Document category is required")
    private DocumentCategory documentCategory;

    private String documentNumber;

    private String uploadedBy;

    private String remarks;
}
