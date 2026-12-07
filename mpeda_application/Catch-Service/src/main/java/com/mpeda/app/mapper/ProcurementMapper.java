package com.mpeda.app.mapper;

import com.mpeda.app.dto.procurement.ProcurementResponse;
import com.mpeda.app.entity.Procurement;
import com.mpeda.app.enums.ProcurementStatus;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class ProcurementMapper {

    public ProcurementResponse toResponse(Procurement entity, OffsetDateTime now) {
        boolean isLocked = entity.getStatus() == ProcurementStatus.RESERVED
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
                .supportingEvidence(entity.getSupportingEvidence() == null
                        ? List.of() : new ArrayList<>(entity.getSupportingEvidence()))
                .status(entity.getStatus())
                .locked(isLocked)
                .lockedAt(entity.getLockedAt())
                .lockedUntil(entity.getLockedUntil())
                .confirmedAt(entity.getConfirmedAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
