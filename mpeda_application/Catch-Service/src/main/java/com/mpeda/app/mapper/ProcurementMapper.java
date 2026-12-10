package com.mpeda.app.mapper;

import com.mpeda.app.dto.procurement.ProcurementCancellationResponse;
import com.mpeda.app.dto.procurement.ProcurementResponse;
import com.mpeda.app.entity.Procurement;
import com.mpeda.app.entity.ProcurementCancellation;
import com.mpeda.app.enums.ProcurementStatus;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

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
                .captainId(entity.getCaptainId())
                .approvedBy(entity.getApprovedBy())
                .speciesId(entity.getSpeciesId())
                .vesselId(entity.getVesselId())
                .tripId(entity.getTripId())
                .catchId(entity.getCatchId())
                .estimatedWeightByCaptain(entity.getEstimatedWeightByCaptain())
                .actualWeight(entity.getActualWeight())
                .variance(entity.getVariance())
                .availableQuantity(entity.getAvailableQuantity())
                .reasons(entity.getReasons() == null ? List.of() : new ArrayList<>(entity.getReasons()))
                .comment(entity.getComment())
                .status(entity.getStatus())
                .locked(isLocked)
                .lockedAt(entity.getLockedAt())
                .lockedUntil(entity.getLockedUntil())
                .confirmedAt(entity.getConfirmedAt())
                .lotId(entity.getLotId())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public ProcurementCancellationResponse toCancellationResponse(ProcurementCancellation entity) {
        return ProcurementCancellationResponse.builder()
                .id(entity.getId())
                .procurementId(entity.getProcurementId())
                .buyerId(entity.getBuyerId())
                .sellerId(entity.getSellerId())
                .captainId(entity.getCaptainId())
                .canceledBy(entity.getCanceledBy())
                .speciesId(entity.getSpeciesId())
                .vesselId(entity.getVesselId())
                .tripId(entity.getTripId())
                .catchId(entity.getCatchId())
                .estimatedWeightByCaptain(entity.getEstimatedWeightByCaptain())
                .actualWeight(entity.getActualWeight())
                .variance(entity.getVariance())
                .availableQuantity(entity.getAvailableQuantity())
                .reasons(entity.getReasons() == null ? List.of() : new ArrayList<>(entity.getReasons()))
                .comment(entity.getComment())
                .status(entity.getStatus())
                .cancelledReason(entity.getCancelledReason())
                .lockedAt(entity.getLockedAt())
                .lockedUntil(entity.getLockedUntil())
                .confirmedAt(entity.getConfirmedAt())
                .cancelledAt(entity.getCancelledAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
