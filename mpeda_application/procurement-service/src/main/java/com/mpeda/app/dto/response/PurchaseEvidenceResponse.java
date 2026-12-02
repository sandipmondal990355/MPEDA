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
@Schema(description = "Attached purchase evidence document details")
public class PurchaseEvidenceResponse {

    @Schema(description = "Evidence record UUID", example = "88888888-8888-8888-8888-888888888888")
    private UUID id;

    @Schema(description = "Parent procurement order UUID", example = "77777777-7777-7777-7777-777777777777")
    private UUID procurementId;

    @Schema(description = "Document service document UUID", example = "44444444-4444-4444-4444-444444444444")
    private UUID documentId;

    @Schema(description = "Category/type of evidence document", example = "INVOICE")
    private String documentType;

    @Schema(description = "Evidence attachment timestamp", example = "2026-06-15T10:35:00Z")
    private OffsetDateTime createdAt;
}
