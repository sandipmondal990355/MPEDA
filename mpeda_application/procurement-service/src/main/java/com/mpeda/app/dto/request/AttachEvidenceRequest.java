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
@Schema(description = "Request payload to attach purchase evidence document (invoice, receipt, weight slip) to a procurement. Fields marked with * are mandatory.")
public class AttachEvidenceRequest {

    @NotNull(message = "documentId is required")
    @Schema(description = "* [REQUIRED] Document service UUID reference", requiredMode = Schema.RequiredMode.REQUIRED, example = "44444444-4444-4444-4444-444444444444")
    private UUID documentId;

    @NotBlank(message = "documentType is required")
    @Schema(description = "* [REQUIRED] Category/type of purchase evidence (e.g., INVOICE, RECEIPT, WEIGHT_SLIP, AUCTION_CHIT)", requiredMode = Schema.RequiredMode.REQUIRED, example = "INVOICE")
    private String documentType;
}
