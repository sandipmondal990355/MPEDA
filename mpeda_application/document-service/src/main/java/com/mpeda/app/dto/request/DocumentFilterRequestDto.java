package com.mpeda.app.dto.request;

import com.mpeda.app.enums.DocumentCategory;
import com.mpeda.app.enums.ResourceType;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Request payload for filtering documents by resource with an optional document category")
public class DocumentFilterRequestDto {

    @NotNull(message = "Resource type is required")
    @Schema(description = "Resource module type", requiredMode = Schema.RequiredMode.REQUIRED, example = "VESSEL_SERVICE")
    private ResourceType resourceType;

    @NotBlank(message = "Resource ID is required")
    @Schema(description = "Unique resource identifier (e.g. Vessel ID, User ID)", requiredMode = Schema.RequiredMode.REQUIRED, example = "VES_1001")
    private String resourceId;

    @Schema(description = "Optional document category (IDENTITY_DOCUMENTS, REGISTRATION_CERTIFICATE, OWNER_SIGNATURE, VESSEL_PHOTO). If omitted, all documents for this resource are returned.", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "REGISTRATION_CERTIFICATE")
    private DocumentCategory documentCategory;
}
