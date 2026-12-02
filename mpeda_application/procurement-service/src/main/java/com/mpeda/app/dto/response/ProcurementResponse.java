package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.ProcurementStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Procurement order record with line items and attached purchase evidence")
public class ProcurementResponse {

    @Schema(description = "Procurement UUID", example = "77777777-7777-7777-7777-777777777777")
    private UUID id;

    @Schema(description = "Unique procurement reference number", example = "PROC-2026-0001")
    private String procurementNo;

    @Schema(description = "Seller stakeholder UUID", example = "11111111-1111-1111-1111-111111111111")
    private UUID sellerId;

    @Schema(description = "Buyer / exporter stakeholder UUID", example = "22222222-2222-2222-2222-222222222222")
    private UUID buyerId;

    @Schema(description = "Procurement transaction timestamp", example = "2026-06-15T10:30:00Z")
    private OffsetDateTime procurementDate;

    @Schema(description = "Procurement lifecycle status (DRAFT, RESERVED, CONFIRMED, CANCELLED, CLOSED)", example = "DRAFT")
    private ProcurementStatus status;

    @Schema(description = "Record creation timestamp", example = "2026-06-15T10:30:05Z")
    private OffsetDateTime createdAt;

    @Builder.Default
    @ArraySchema(
            arraySchema = @Schema(description = "List of purchased catch lot line items"),
            schema = @Schema(implementation = ProcurementItemResponse.class)
    )
    private List<ProcurementItemResponse> items = new ArrayList<>();

    @Builder.Default
    @ArraySchema(
            arraySchema = @Schema(description = "List of attached purchase evidence documents"),
            schema = @Schema(implementation = PurchaseEvidenceResponse.class)
    )
    private List<PurchaseEvidenceResponse> evidence = new ArrayList<>();
}
