package com.mpeda.app.service;

import com.mpeda.app.dto.request.AddProcurementItemRequest;
import com.mpeda.app.dto.request.AttachEvidenceRequest;
import com.mpeda.app.dto.request.CreateProcurementRequest;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.ProcurementItemResponse;
import com.mpeda.app.dto.response.ProcurementResponse;
import com.mpeda.app.dto.response.PurchaseEvidenceResponse;
import com.mpeda.app.entity.enums.ProcurementStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface ProcurementService {

    ProcurementResponse createProcurement(CreateProcurementRequest request);

    PagedResponse<ProcurementResponse> searchProcurements(
            UUID buyerId,
            UUID sellerId,
            ProcurementStatus status,
            OffsetDateTime dateFrom,
            OffsetDateTime dateTo,
            int page,
            int size
    );

    ProcurementResponse getProcurementById(UUID id);

    ProcurementItemResponse addProcurementItem(UUID procurementId, AddProcurementItemRequest request);

    PurchaseEvidenceResponse attachEvidence(UUID procurementId, AttachEvidenceRequest request);
}
