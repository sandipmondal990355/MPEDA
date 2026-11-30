package com.mpeda.app.mapper;

import com.mpeda.app.dto.CreateHaulRequest;
import com.mpeda.app.dto.GpsPointRequest;
import com.mpeda.app.dto.GpsPointResponse;
import com.mpeda.app.dto.HaulResponse;
import com.mpeda.app.entity.Haul;
import com.mpeda.app.entity.HaulLocation;
import org.springframework.stereotype.Component;

import java.math.RoundingMode;

@Component
public class HaulMapper {

    public Haul toHaul(CreateHaulRequest request) {
        Haul haul = new Haul();
        haul.setHaulNo(request.getHaulNo().trim());
        haul.setGearId(request.getGearId());
        haul.setStartedAt(request.getStartedAt());
        haul.setAreaCode(request.getAreaCode());
        return haul;
    }

    public HaulResponse toHaulResponse(Haul haul) {
        return HaulResponse.builder()
                .id(haul.getId())
                .tripId(haul.getTrip().getId())
                .haulNo(haul.getHaulNo())
                .gearId(haul.getGearId())
                .startedAt(haul.getStartedAt())
                .endedAt(haul.getEndedAt())
                .areaCode(haul.getAreaCode())
                .status(haul.getStatus())
                .build();
    }

    public HaulLocation toLocation(GpsPointRequest request) {
        HaulLocation location = new HaulLocation();
        location.setLatitude(request.getLatitude().setScale(7, RoundingMode.HALF_UP));
        location.setLongitude(request.getLongitude().setScale(7, RoundingMode.HALF_UP));
        location.setCapturedAt(request.getCapturedAt());
        location.setAccuracyMeters(request.getAccuracyMeters() == null
                ? null
                : request.getAccuracyMeters().setScale(2, RoundingMode.HALF_UP));
        return location;
    }

    public GpsPointResponse toGpsPointResponse(HaulLocation location) {
        return GpsPointResponse.builder()
                .id(location.getId())
                .haulId(location.getHaul().getId())
                .latitude(location.getLatitude())
                .longitude(location.getLongitude())
                .capturedAt(location.getCapturedAt())
                .accuracyMeters(location.getAccuracyMeters())
                .build();
    }
}