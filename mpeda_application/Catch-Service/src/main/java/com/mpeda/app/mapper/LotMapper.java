package com.mpeda.app.mapper;

import com.mpeda.app.dto.lot.LotItemResponse;
import com.mpeda.app.dto.lot.LotResponse;
import com.mpeda.app.entity.Lot;
import com.mpeda.app.entity.LotItem;
import org.springframework.stereotype.Component;

@Component
public class LotMapper {

    public LotResponse toResponse(Lot lot) {
        return LotResponse.builder()
                .id(lot.getId())
                .lotNo(lot.getLotNo())
                .landingId(lot.getLanding().getId())
                .quantity(lot.getQuantity())
                .unit(lot.getUnit())
                .status(lot.getStatus())
                .createdAt(lot.getCreatedAt())
                .items(lot.getItems().stream().map(this::toItemResponse).toList())
                .build();
    }

    public LotItemResponse toItemResponse(LotItem item) {
        return LotItemResponse.builder()
                .id(item.getId())
                .lotId(item.getLot().getId())
                .catchId(item.getCatchId())
                .quantity(item.getQuantity())
                .build();
    }
}