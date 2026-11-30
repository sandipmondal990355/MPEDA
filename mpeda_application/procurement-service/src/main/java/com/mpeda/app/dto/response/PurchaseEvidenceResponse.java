package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Purchase evidence document details")
public class PurchaseEvidenceResponse {

    @Schema(description = "Evidence record ID")
    private UUID id;

    @Schema(description = "Procurement reference ID")
    private UUID procurementId;

    @Schema(description = "Document service document ID")
    private UUID documentId;

    @Schema(description = "Document type")
    private String documentType;

    @Schema(description = "Created timestamp")
    private OffsetDateTime createdAt;
}
