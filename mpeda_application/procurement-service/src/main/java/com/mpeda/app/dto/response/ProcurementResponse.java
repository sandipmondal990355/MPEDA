package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.ProcurementStatus;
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
@Schema(description = "Procurement record details")
public class ProcurementResponse {

    @Schema(description = "Procurement ID")
    private UUID id;

    @Schema(description = "Unique procurement number")
    private String procurementNo;

    @Schema(description = "Seller reference UUID")
    private UUID sellerId;

    @Schema(description = "Buyer reference UUID")
    private UUID buyerId;

    @Schema(description = "Procurement date")
    private OffsetDateTime procurementDate;

    @Schema(description = "Procurement status")
    private ProcurementStatus status;

    @Schema(description = "Created timestamp")
    private OffsetDateTime createdAt;

    @Builder.Default
    @Schema(description = "List of procurement line items")
    private List<ProcurementItemResponse> items = new ArrayList<>();

    @Builder.Default
    @Schema(description = "List of attached purchase evidence documents")
    private List<PurchaseEvidenceResponse> evidence = new ArrayList<>();
}
