package com.mpeda.app.mapper;

import com.mpeda.app.dto.CatchQuantityRequest;
import com.mpeda.app.dto.landing.CreateLandingRequest;
import com.mpeda.app.dto.landing.LandingItemResponse;
import com.mpeda.app.dto.landing.LandingResponse;
import com.mpeda.app.entity.Landing;
import com.mpeda.app.entity.LandingItem;
import com.mpeda.app.utils.QuantityUtils;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class LandingMapper {

    public Landing toLanding(CreateLandingRequest request) {
        Landing landing = new Landing();
        landing.setTripId(request.getTripId());
        landing.setLandingCentreId(request.getLandingCentreId());
        landing.setLandedAt(request.getLandedAt());
        applyGps(landing, request.getLatitude(), request.getLongitude());
        return landing;
    }

    public void applyGps(Landing landing, BigDecimal latitude, BigDecimal longitude) {
        if (latitude != null && longitude != null) {
            landing.setLatitude(latitude.setScale(7, RoundingMode.HALF_UP));
            landing.setLongitude(longitude.setScale(7, RoundingMode.HALF_UP));
        }
    }

    public LandingItem toItem(Landing landing, CatchQuantityRequest request) {
        LandingItem item = new LandingItem();
        item.setLanding(landing);
        item.setCatchId(request.getCatchId());
        item.setQuantity(QuantityUtils.qty(request.getQuantity()));
        item.setUnit(QuantityUtils.normalizeUnit(request.getUnit()));
        return item;
    }

    public LandingResponse toResponse(Landing landing) {
        return LandingResponse.builder()
                .id(landing.getId())
                .tripId(landing.getTripId())
                .landingCentreId(landing.getLandingCentreId())
                .landedAt(landing.getLandedAt())
                .latitude(landing.getLatitude())
                .longitude(landing.getLongitude())
                .status(landing.getStatus())
                .items(landing.getItems().stream().map(this::toItemResponse).toList())
                .build();
    }

    public LandingItemResponse toItemResponse(LandingItem item) {
        return LandingItemResponse.builder()
                .id(item.getId())
                .landingId(item.getLanding().getId())
                .catchId(item.getCatchId())
                .quantity(item.getQuantity())
                .unit(item.getUnit())
                .build();
    }
}
