package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload to attach purchase evidence document to a procurement")
public class AttachEvidenceRequest {

    @NotNull(message = "documentId is required")
    @Schema(description = "Document service ID reference", requiredMode = Schema.RequiredMode.REQUIRED)
    private UUID documentId;

    @NotBlank(message = "documentType is required")
    @Schema(description = "Type/category of purchase evidence", example = "INVOICE", requiredMode = Schema.RequiredMode.REQUIRED)
    private String documentType;
}
