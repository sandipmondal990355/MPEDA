////package com.mpeda.app.mapper;
////
////import com.mpeda.app.dto.CatchItemRequest;
////import com.mpeda.app.dto.CatchResponse;
////import com.mpeda.app.dto.CreateCatchRequest;
////import com.mpeda.app.dto.UpdateCatchRequest;
////import com.mpeda.app.entity.CatchLocation;
////import com.mpeda.app.entity.CatchRecord;
////import org.springframework.stereotype.Component;
////
////import java.math.BigDecimal;
////import java.math.RoundingMode;
////import java.time.OffsetDateTime;
////import java.util.ArrayList;
////import java.util.Comparator;
////import java.util.List;
////import java.util.Objects;
////import java.util.stream.Collectors;
////
////@Component
////public class CatchMapper {
////
////    private static final String DEFAULT_UNIT = "KG";
////
////    /** Request -> new entity. catchNo is set by the service. */
////    public CatchRecord toEntity(CreateCatchRequest request, CatchItemRequest item, String clientTransactionId) {
////        CatchRecord entity = new CatchRecord();
////        entity.setTripId(request.getTripId());
////        entity.setHaulId(request.getHaulId());
////        entity.setSpeciesId(item.getSpeciesId());
////        entity.setQuantity(item.getQuantity().setScale(3, RoundingMode.HALF_UP));
////        entity.setUnit(normalizeUnit(item.getUnit()));
////        entity.setFishingAreaCode(blankToNull(request.getFishingAreaCode()));
////        entity.setCaughtAt(request.getCaughtAt());
////        entity.setClientTransactionId(clientTransactionId);
////
////        entity.setCatchDate(request.getCatchDate());
////        entity.setFishingGear(normalizeGear(request.getFishingGear()));
////        entity.setTotalBox(request.getTotalBox());
////        entity.setEstimatedBoxWeight(scaleOrNull(request.getEstimatedBoxWeight()));
////        entity.setPresentation(blankToNull(request.getPresentation()));
////        return entity;
////    }
////
////    /** Lat/long from the request; capturedAt = caughtAt, or now if caughtAt is missing. */
////    public CatchLocation toLocation(CreateCatchRequest request) {
////        CatchLocation location = new CatchLocation();
////        location.setLatitude(request.getLatitude().setScale(7, RoundingMode.HALF_UP));
////        location.setLongitude(request.getLongitude().setScale(7, RoundingMode.HALF_UP));
////        location.setCapturedAt(request.getCaughtAt() != null ? request.getCaughtAt() : OffsetDateTime.now());
////        return location;
////    }
////
////    /** Includes lat/long. Call inside a transaction (locations are lazy). */
////    public CatchResponse toResponse(CatchRecord entity) {
////        CatchResponse response = toSummary(entity);
////        entity.getLocations().stream()
////                .min(Comparator.comparing(CatchLocation::getCapturedAt))
////                .ifPresent(l -> {
////                    response.setLatitude(l.getLatitude());
////                    response.setLongitude(l.getLongitude());
////                });
////        return response;
////    }
////
////    /** Without lat/long; used for list results to avoid N+1 queries. */
////    public CatchResponse toSummary(CatchRecord entity) {
////        CatchLocation location = entity.getLocations().stream()
////                .min(Comparator.comparing(CatchLocation::getCapturedAt))
////                .orElse(null);
////        return CatchResponse.builder()
////                .id(entity.getId())
////                .catchNo(entity.getCatchNo())
////                .tripId(entity.getTripId())
////                .haulId(entity.getHaulId())
////                .speciesId(entity.getSpeciesId())
////                .quantity(entity.getQuantity())
////                .unit(entity.getUnit())
////                .totalBox(entity.getTotalBox())
////                .estimatedBoxWeight(entity.getEstimatedBoxWeight())
////                .presentation(entity.getPresentation())
////                .fishingAreaCode(entity.getFishingAreaCode())
////                .catchDate(entity.getCatchDate())
////                .caughtAt(entity.getCaughtAt())
////                .fishingGear(entity.getFishingGear() == null
////                        ? List.of() : new ArrayList<>(entity.getFishingGear()))
////                .status(entity.getStatus())
////                .clientTransactionId(entity.getClientTransactionId())
////                .latitude(location != null ? location.getLatitude() : null)
////                .longitude(location != null ? location.getLongitude() : null)
////                .createdAt(entity.getCreatedAt())
////                .build();
////    }
////
////    private String normalizeUnit(String unit) {
////        return (unit == null || unit.isBlank()) ? DEFAULT_UNIT : unit.trim().toUpperCase();
////    }
////
////    private String blankToNull(String value) {
////        return (value == null || value.isBlank()) ? null : value.trim();
////    }
////
////    private BigDecimal scaleOrNull(BigDecimal value) {
////        return value == null ? null : value.setScale(3, RoundingMode.HALF_UP);
////    }
////
////    /** Removes nulls and duplicates; never returns null. */
////    private List<UUID> normalizeGear(List<UUID> ids) {
////        if (ids == null) {
////            return new ArrayList<>();
////        }
////        return ids.stream()
////                .filter(Objects::nonNull)
////                .distinct()
////                .collect(Collectors.toCollection(ArrayList::new));
////    }
////
////    public void applyUpdate(CatchRecord entity, UpdateCatchRequest request) {
////        if (request.getSpeciesId() != null) {
////            entity.setSpeciesId(request.getSpeciesId());
////        }
////        if (request.getHaulId() != null) {
////            entity.setHaulId(request.getHaulId());
////        }
////        if (request.getQuantity() != null) {
////            entity.setQuantity(request.getQuantity().setScale(3, RoundingMode.HALF_UP));
////        }
////        if (request.getUnit() != null) {
////            entity.setUnit(normalizeUnit(request.getUnit()));
////        }
////        if (request.getTotalBox() != null) {
////            entity.setTotalBox(request.getTotalBox());
////        }
////        if (request.getEstimatedBoxWeight() != null) {
////            entity.setEstimatedBoxWeight(scaleOrNull(request.getEstimatedBoxWeight()));
////        }
////        if (request.getPresentation() != null) {
////            entity.setPresentation(blankToNull(request.getPresentation()));   // blank clears it
////        }
////        if (request.getFishingAreaCode() != null) {
////            entity.setFishingAreaCode(blankToNull(request.getFishingAreaCode()));
////        }
////        if (request.getCatchDate() != null) {
////            entity.setCatchDate(request.getCatchDate());
////        }
////        if (request.getCaughtAt() != null) {
////            entity.setCaughtAt(request.getCaughtAt());
////        }
////        if (request.getFishingGear() != null) {                               // [] clears the list
////            entity.setFishingGear(normalizeGear(request.getFishingGear()));
////        }
////        if (request.getLatitude() != null) {
////            CatchLocation location = entity.getLocations().stream()
////                    .min(Comparator.comparing(CatchLocation::getCapturedAt))
////                    .orElseGet(() -> {
////                        CatchLocation created = new CatchLocation();
////                        created.setCapturedAt(entity.getCaughtAt() != null
////                                ? entity.getCaughtAt() : OffsetDateTime.now());
////                        entity.addLocation(created);
////                        return created;
////                    });
////            location.setLatitude(request.getLatitude().setScale(7, RoundingMode.HALF_UP));
////            location.setLongitude(request.getLongitude().setScale(7, RoundingMode.HALF_UP));
////        }
////    }
////}
//
//package com.mpeda.app.mapper;
//
//import com.mpeda.app.dto.CatchItemRequest;
//import com.mpeda.app.dto.CatchResponse;
//import com.mpeda.app.dto.CreateCatchRequest;
//import com.mpeda.app.dto.UpdateCatchRequest;
//import com.mpeda.app.entity.CatchLocation;
//import com.mpeda.app.entity.CatchRecord;
//import org.springframework.stereotype.Component;
//
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.OffsetDateTime;
//import java.util.ArrayList;
//import java.util.Comparator;
//import java.util.List;
//import java.util.Objects;
//import java.util.UUID;
//import java.util.stream.Collectors;
//
//@Component
//public class CatchMapper {
//
//    private static final String DEFAULT_UNIT = "KG";
//
//    /** Request -> new entity. catchNo is set by the service. */
//    /** Request + item -> new entity. catchNo is set by the service. */
//    public CatchRecord toEntity(CreateCatchRequest request, CatchItemRequest item, String clientTransactionId) {
//        CatchRecord entity = new CatchRecord();
//        entity.setTripId(request.getTripId());
//        entity.setCatchDate(request.getCatchDate());
//        entity.setClientTransactionId(clientTransactionId);
//
//        entity.setSpeciesId(item.getSpeciesId());
//        entity.setQuantity(item.getQuantity().setScale(3, RoundingMode.HALF_UP));
//        entity.setUnit(normalizeUnit(item.getUnit()));
//        entity.setHaulId(item.getHaulId());
//        entity.setTotalBox(item.getTotalBox());
//        entity.setEstimatedBoxWeight(scaleOrNull(item.getEstimatedBoxWeight()));
//        entity.setPresentation(blankToNull(item.getPresentation()));
//        entity.setCaughtAt(item.getCaughtAt());
//        entity.setFishingAreaCode(blankToNull(item.getFishingAreaCode()));
//        entity.setFishingGear(normalizeGear(item.getFishingGear()));
//        return entity;
//    }
//
//    /** Lat/long from the item; capturedAt = item caughtAt, or now if missing. */
//    public CatchLocation toLocation(CatchItemRequest item) {
//        CatchLocation location = new CatchLocation();
//        location.setLatitude(item.getLatitude().setScale(7, RoundingMode.HALF_UP));
//        location.setLongitude(item.getLongitude().setScale(7, RoundingMode.HALF_UP));
//        location.setCapturedAt(item.getCaughtAt() != null ? item.getCaughtAt() : OffsetDateTime.now());
//        return location;
//    }
//
//    /** Includes lat/long. Call inside a transaction (locations are lazy). */
//    public CatchResponse toResponse(CatchRecord entity) {
//        CatchResponse response = toSummary(entity);
//        entity.getLocations().stream()
//                .min(Comparator.comparing(CatchLocation::getCapturedAt))
//                .ifPresent(l -> {
//                    response.setLatitude(l.getLatitude());
//                    response.setLongitude(l.getLongitude());
//                });
//        return response;
//    }
//
//    /** Without lat/long; used for list results to avoid N+1 queries. */
//    public CatchResponse toSummary(CatchRecord entity) {
//        CatchLocation location = entity.getLocations().stream()
//                .min(Comparator.comparing(CatchLocation::getCapturedAt))
//                .orElse(null);
//        return CatchResponse.builder()
//                .id(entity.getId())
//                .catchNo(entity.getCatchNo())
//                .tripId(entity.getTripId())
//                .haulId(entity.getHaulId())
//                .speciesId(entity.getSpeciesId())
//                .quantity(entity.getQuantity())
//                .unit(entity.getUnit())
//                .totalBox(entity.getTotalBox())
//                .estimatedBoxWeight(entity.getEstimatedBoxWeight())
//                .presentation(entity.getPresentation())
//                .fishingAreaCode(entity.getFishingAreaCode())
//                .catchDate(entity.getCatchDate())
//                .caughtAt(entity.getCaughtAt())
//                .fishingGear(entity.getFishingGear() == null
//                        ? List.of() : new ArrayList<>(entity.getFishingGear()))
//                .status(entity.getStatus())
//                .clientTransactionId(entity.getClientTransactionId())
//                .latitude(location != null ? location.getLatitude() : null)
//                .longitude(location != null ? location.getLongitude() : null)
//                .createdAt(entity.getCreatedAt())
//                .build();
//    }
//
//    private String normalizeUnit(String unit) {
//        return (unit == null || unit.isBlank()) ? DEFAULT_UNIT : unit.trim().toUpperCase();
//    }
//
//    private String blankToNull(String value) {
//        return (value == null || value.isBlank()) ? null : value.trim();
//    }
//
//    private BigDecimal scaleOrNull(BigDecimal value) {
//        return value == null ? null : value.setScale(3, RoundingMode.HALF_UP);
//    }
//
//    /** Removes nulls and duplicates; never returns null. */
//    private List<UUID> normalizeGear(List<UUID> ids) {
//        if (ids == null) {
//            return new ArrayList<>();
//        }
//        return ids.stream()
//                .filter(Objects::nonNull)
//                .distinct()
//                .collect(Collectors.toCollection(ArrayList::new));
//    }
//
//    public void applyUpdate(CatchRecord entity, UpdateCatchRequest request) {
//        if (request.getSpeciesId() != null) {
//            entity.setSpeciesId(request.getSpeciesId());
//        }
//        if (request.getHaulId() != null) {
//            entity.setHaulId(request.getHaulId());
//        }
//        if (request.getQuantity() != null) {
//            entity.setQuantity(request.getQuantity().setScale(3, RoundingMode.HALF_UP));
//        }
//        if (request.getUnit() != null) {
//            entity.setUnit(normalizeUnit(request.getUnit()));
//        }
//        if (request.getTotalBox() != null) {
//            entity.setTotalBox(request.getTotalBox());
//        }
//        if (request.getEstimatedBoxWeight() != null) {
//            entity.setEstimatedBoxWeight(scaleOrNull(request.getEstimatedBoxWeight()));
//        }
//        if (request.getPresentation() != null) {
//            entity.setPresentation(blankToNull(request.getPresentation()));   // blank clears it
//        }
//        if (request.getFishingAreaCode() != null) {
//            entity.setFishingAreaCode(blankToNull(request.getFishingAreaCode()));
//        }
//        if (request.getCatchDate() != null) {
//            entity.setCatchDate(request.getCatchDate());
//        }
//        if (request.getCaughtAt() != null) {
//            entity.setCaughtAt(request.getCaughtAt());
//        }
//        if (request.getFishingGear() != null) {                               // [] clears the list
//            entity.setFishingGear(normalizeGear(request.getFishingGear()));
//        }
//        if (request.getLatitude() != null) {
//            CatchLocation location = entity.getLocations().stream()
//                    .min(Comparator.comparing(CatchLocation::getCapturedAt))
//                    .orElseGet(() -> {
//                        CatchLocation created = new CatchLocation();
//                        created.setCapturedAt(entity.getCaughtAt() != null
//                                ? entity.getCaughtAt() : OffsetDateTime.now());
//                        entity.addLocation(created);
//                        return created;
//                    });
//            location.setLatitude(request.getLatitude().setScale(7, RoundingMode.HALF_UP));
//            location.setLongitude(request.getLongitude().setScale(7, RoundingMode.HALF_UP));
//        }
//    }
//}


package com.mpeda.app.mapper;

import com.mpeda.app.dto.CatchItemRequest;
import com.mpeda.app.dto.CatchResponse;
import com.mpeda.app.dto.CreateCatchRequest;
import com.mpeda.app.dto.UpdateCatchRequest;
import com.mpeda.app.entity.CatchLocation;
import com.mpeda.app.entity.CatchRecord;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class CatchMapper {

    private static final String DEFAULT_UNIT = "KG";

    /** Request + item -> new entity. catchNo and status are set by the service. */
    public CatchRecord toEntity(CreateCatchRequest request, CatchItemRequest item, String clientTransactionId) {
        CatchRecord entity = new CatchRecord();
        entity.setTripId(request.getTripId());
        entity.setCatchDate(request.getCatchDate());
        entity.setClientTransactionId(clientTransactionId);

        entity.setSpeciesId(item.getSpeciesId());
        entity.setQuantity(item.getQuantity().setScale(3, RoundingMode.HALF_UP));
        entity.setUnit(normalizeUnit(item.getUnit()));
        entity.setHaulId(item.getHaulId());
        entity.setTotalBox(item.getTotalBox());
        entity.setEstimatedBoxWeight(scaleOrNull(item.getEstimatedBoxWeight()));
        entity.setPresentation(blankToNull(item.getPresentation()));
        entity.setCaughtAt(item.getCaughtAt());
        entity.setFishingAreaCode(blankToNull(item.getFishingAreaCode()));
        entity.setFishingGear(normalizeGear(item.getFishingGear()));
        return entity;
    }

    /** Lat/long from the item; capturedAt = item caughtAt, or now if missing. */
    public CatchLocation toLocation(CatchItemRequest item) {
        CatchLocation location = new CatchLocation();
        location.setLatitude(item.getLatitude().setScale(7, RoundingMode.HALF_UP));
        location.setLongitude(item.getLongitude().setScale(7, RoundingMode.HALF_UP));
        location.setCapturedAt(item.getCaughtAt() != null ? item.getCaughtAt() : OffsetDateTime.now());
        return location;
    }

    /** Includes lat/long. Call inside a transaction (locations are lazy). */
    public CatchResponse toResponse(CatchRecord entity) {
        return toSummary(entity);
    }

    /** Used for single and list results. */
    public CatchResponse toSummary(CatchRecord entity) {
        CatchLocation location = entity.getLocations().stream()
                .min(Comparator.comparing(CatchLocation::getCapturedAt))
                .orElse(null);
        return CatchResponse.builder()
                .id(entity.getId())
                .catchNo(entity.getCatchNo())
                .tripId(entity.getTripId())
                .haulId(entity.getHaulId())
                .speciesId(entity.getSpeciesId())
                .quantity(entity.getQuantity())
                .unit(entity.getUnit())
                .totalBox(entity.getTotalBox())
                .estimatedBoxWeight(entity.getEstimatedBoxWeight())
                .presentation(entity.getPresentation())
                .fishingAreaCode(entity.getFishingAreaCode())
                .catchDate(entity.getCatchDate())
                .caughtAt(entity.getCaughtAt())
                .fishingGear(entity.getFishingGear() == null
                        ? List.of() : new ArrayList<>(entity.getFishingGear()))
                .status(entity.getStatus())
                .clientTransactionId(entity.getClientTransactionId())
                .latitude(location != null ? location.getLatitude() : null)
                .longitude(location != null ? location.getLongitude() : null)
                .createdAt(entity.getCreatedAt())
                .build();
    }

    public void applyUpdate(CatchRecord entity, UpdateCatchRequest request) {
        if (request.getSpeciesId() != null) {
            entity.setSpeciesId(request.getSpeciesId());
        }
        if (request.getHaulId() != null) {
            entity.setHaulId(request.getHaulId());
        }
        if (request.getQuantity() != null) {
            entity.setQuantity(request.getQuantity().setScale(3, RoundingMode.HALF_UP));
        }
        if (request.getUnit() != null) {
            entity.setUnit(normalizeUnit(request.getUnit()));
        }
        if (request.getTotalBox() != null) {
            entity.setTotalBox(request.getTotalBox());
        }
        if (request.getEstimatedBoxWeight() != null) {
            entity.setEstimatedBoxWeight(scaleOrNull(request.getEstimatedBoxWeight()));
        }
        if (request.getPresentation() != null) {
            entity.setPresentation(blankToNull(request.getPresentation()));   // blank clears it
        }
        if (request.getFishingAreaCode() != null) {
            entity.setFishingAreaCode(blankToNull(request.getFishingAreaCode()));
        }
        if (request.getCatchDate() != null) {
            entity.setCatchDate(request.getCatchDate());
        }
        if (request.getCaughtAt() != null) {
            entity.setCaughtAt(request.getCaughtAt());
        }
        if (request.getFishingGear() != null) {                               // [] clears the list
            entity.setFishingGear(normalizeGear(request.getFishingGear()));
        }
        if (request.getLatitude() != null) {
            CatchLocation location = entity.getLocations().stream()
                    .min(Comparator.comparing(CatchLocation::getCapturedAt))
                    .orElseGet(() -> {
                        CatchLocation created = new CatchLocation();
                        created.setCapturedAt(entity.getCaughtAt() != null
                                ? entity.getCaughtAt() : OffsetDateTime.now());
                        entity.addLocation(created);
                        return created;
                    });
            location.setLatitude(request.getLatitude().setScale(7, RoundingMode.HALF_UP));
            location.setLongitude(request.getLongitude().setScale(7, RoundingMode.HALF_UP));
        }
    }

    private String normalizeUnit(String unit) {
        return (unit == null || unit.isBlank()) ? DEFAULT_UNIT : unit.trim().toUpperCase();
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private BigDecimal scaleOrNull(BigDecimal value) {
        return value == null ? null : value.setScale(3, RoundingMode.HALF_UP);
    }

    /** Removes nulls and duplicates; never returns null. */
    private List<UUID> normalizeGear(List<UUID> ids) {
        if (ids == null) {
            return new ArrayList<>();
        }
        return ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }
}