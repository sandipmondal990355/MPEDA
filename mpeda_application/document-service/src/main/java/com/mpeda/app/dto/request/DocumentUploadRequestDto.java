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
@Schema(description = "Metadata payload for single document upload. Fields marked with * are required.")
public class DocumentUploadRequestDto {

    @NotNull(message = "Resource type is required")
    @Schema(description = "* [REQUIRED] Calling resource/module type (IDENTITY_SERVICE, VESSEL_SERVICE, CATCH_SERVICE, LOGISTICS_SERVICE, MASTER_DATA_SERVICE)", requiredMode = Schema.RequiredMode.REQUIRED, example = "VESSEL_SERVICE")
    private ResourceType resourceType;

    @NotBlank(message = "Resource ID is required")
    @Schema(description = "* [REQUIRED] Unique identifier of the resource (e.g. Vessel ID, User ID)", requiredMode = Schema.RequiredMode.REQUIRED, example = "VES_1001")
    private String resourceId;

    @NotNull(message = "Document category is required")
    @Schema(description = "* [REQUIRED] Document classification category (IDENTITY_DOCUMENTS, REGISTRATION_CERTIFICATE, OWNER_SIGNATURE, VESSEL_PHOTO)", requiredMode = Schema.RequiredMode.REQUIRED, example = "REGISTRATION_CERTIFICATE")
    private DocumentCategory documentCategory;

    @Schema(description = "[OPTIONAL] Document identification number (e.g. Aadhaar, PAN, Registration number). Saved encrypted in the database.", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "1234-5678-9012")
    private String documentNumber;

    @Schema(description = "[OPTIONAL] Authenticated uploader user ID (automatically populated from JWT token when uploaded via controller)", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "VO-2026-00001")
    private String uploadedBy;

    @Schema(description = "[OPTIONAL] Remarks or upload notes", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "Initial registration certificate")
    private String remarks;
}
