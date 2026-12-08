package com.mpeda.app.mapper;

import com.mpeda.app.dto.procurement.ProcurementCancellationResponse;
import com.mpeda.app.dto.procurement.ProcurementResponse;
import com.mpeda.app.entity.Procurement;
import com.mpeda.app.entity.ProcurementCancellation;
import com.mpeda.app.enums.ProcurementStatus;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
public class ProcurementMapper {

    public ProcurementResponse toResponse(Procurement entity, OffsetDateTime now) {
        boolean isLocked = ProcurementStatus.isReservedStatus(entity.getStatus())
                && entity.getLockedUntil() != null
                && entity.getLockedUntil().isAfter(now);

        return ProcurementResponse.builder()
                .id(entity.getId())
                .buyerId(entity.getBuyerId())
                .sellerId(entity.getSellerId())
                .speciesId(entity.getSpeciesId())
                .vesselId(entity.getVesselId())
                .tripId(entity.getTripId())
                .catchId(entity.getCatchId())
                .estimatedWeightByCaptain(entity.getEstimatedWeightByCaptain())
                .actualWeight(entity.getActualWeight())
                .variance(entity.getVariance())
                .availableQuantity(entity.getAvailableQuantity())
                .remarks(entity.getRemarks())
                .comment(entity.getComment())
                .status(entity.getStatus())
                .locked(isLocked)
                .lockedAt(entity.getLockedAt())
                .lockedUntil(entity.getLockedUntil())
                .confirmedAt(entity.getConfirmedAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public ProcurementCancellationResponse toCancellationResponse(ProcurementCancellation entity) {
        return ProcurementCancellationResponse.builder()
                .id(entity.getId())
                .procurementId(entity.getProcurementId())
                .status(entity.getStatus())
                .cancelledReason(entity.getCancelledReason())
                .cancelledAt(entity.getCancelledAt())
                .build();
    }
}
