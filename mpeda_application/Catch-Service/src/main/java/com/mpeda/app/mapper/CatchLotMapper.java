package com.mpeda.app.mapper;

import com.mpeda.app.dto.catchlot.CatchLotResponse;
import com.mpeda.app.entity.CatchLot;
import org.springframework.stereotype.Component;

@Component
public class CatchLotMapper {

    public CatchLotResponse toResponse(CatchLot lot, String speciesName) {
        return CatchLotResponse.builder()
                .id(lot.getId())
                .lotNo(lot.getLotNo())
                .vesselId(lot.getVesselId())
                .vesselData(lot.getVesselData())
                .tripId(lot.getTripId())
                .tripData(lot.getTripData())
                .speciesId(lot.getSpeciesId())
                .speciesName(speciesName)
                .quantity(lot.getQuantity())
                .unit(lot.getUnit())
                .buyerId(lot.getBuyerId())
                .sellerId(lot.getSellerId())
                .vesselOwner(lot.getVesselOwner())
                .date(lot.getLotDate())
                .status(lot.getStatus())
                .createdAt(lot.getCreatedAt())
                .updatedAt(lot.getUpdatedAt())
                .build();
    }
}
