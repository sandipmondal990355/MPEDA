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
@Schema(description = "Request payload for filtering active documents by resource with an optional document category. Fields marked with * are required.")
public class DocumentFilterRequestDto {

    @NotNull(message = "Resource type is required")
    @Schema(description = "* [REQUIRED] Calling resource/module type (IDENTITY_SERVICE, VESSEL_SERVICE, CATCH_SERVICE, LOGISTICS_SERVICE, MASTER_DATA_SERVICE)", requiredMode = Schema.RequiredMode.REQUIRED, example = "VESSEL_SERVICE")
    private ResourceType resourceType;

    @NotBlank(message = "Resource ID is required")
    @Schema(description = "* [REQUIRED] Unique resource identifier (e.g. Vessel ID, User ID)", requiredMode = Schema.RequiredMode.REQUIRED, example = "VES_1001")
    private String resourceId;

    @Schema(description = "[OPTIONAL] Document category filter (IDENTITY_DOCUMENTS, REGISTRATION_CERTIFICATE, OWNER_SIGNATURE, VESSEL_PHOTO). If omitted, all active documents for this resource are returned.", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "REGISTRATION_CERTIFICATE")
    private DocumentCategory documentCategory;
}
