package com.mpeda.app.service;

import com.mpeda.app.dto.*;
import com.mpeda.app.entity.Shipment;
import com.mpeda.app.entity.ShipmentItem;
import com.mpeda.app.entity.ShipmentStatus;
import com.mpeda.app.entity.ShipmentVehicle;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.NotFoundException;
import com.mpeda.app.repository.ShipmentItemRepository;
import com.mpeda.app.repository.ShipmentRepository;
import com.mpeda.app.repository.ShipmentVehicleRepository;
import com.mpeda.app.util.JsonPayload;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ShipmentService {

    private static final Set<ShipmentStatus> ACTIVE_STATUSES = EnumSet.of(
            ShipmentStatus.CREATED, ShipmentStatus.DISPATCHED, ShipmentStatus.IN_TRANSIT, ShipmentStatus.ARRIVED);

    private final ShipmentRepository shipments;
    private final ShipmentVehicleRepository vehicles;
    private final ShipmentItemRepository items;
    private final LogisticsEventService events;

    public ShipmentService(ShipmentRepository shipments, ShipmentVehicleRepository vehicles,
                           ShipmentItemRepository items, LogisticsEventService events) {
        this.shipments = shipments;
        this.vehicles = vehicles;
        this.items = items;
        this.events = events;
    }

    // 1. POST /shipments ------------------------------------------------------------------------------------

    @Transactional
    public ShipmentResponse create(CreateShipmentRequest req) {
        if (shipments.existsBySourceLocationIdAndDestinationPlantIdAndPlannedAtAndStatusIn(
                req.sourceLocationId(), req.destinationPlantId(), req.plannedAt(), ACTIVE_STATUSES)) {
            throw new ConflictException("An active shipment already exists for this source, plant and planned time");
        }
        OffsetDateTime now = OffsetDateTime.now();
        Shipment s = new Shipment();
        s.setShipmentNo(nextShipmentNo(now));
        s.setSourceLocationId(req.sourceLocationId());
        s.setDestinationPlantId(req.destinationPlantId());
        s.setPlannedAt(req.plannedAt());
        s.setStatus(ShipmentStatus.CREATED);
        s.setCreatedAt(now);
        s = shipments.save(s);

        events.record(s.getId(), "SHIPMENT_CREATED", now, null, null, JsonPayload.of(
                "shipmentNo", s.getShipmentNo(),
                "sourceLocationId", s.getSourceLocationId(),
                "destinationPlantId", s.getDestinationPlantId(),
                "plannedAt", s.getPlannedAt()));
        return toResponse(s, true);
    }

    // 2. GET /shipments -------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResponse<ShipmentResponse> search(ShipmentStatus status, UUID plantId,
                                                 LocalDate dateFrom, LocalDate dateTo, int page, int size) {
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw new BadRequestException("dateFrom must not be after dateTo");
        }
        // dates are interpreted as UTC calendar days on planned_at; dateTo is inclusive
        OffsetDateTime from = dateFrom == null ? null : dateFrom.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        OffsetDateTime toExclusive = dateTo == null ? null : dateTo.plusDays(1).atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();

        Specification<Shipment> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (status != null) {
                p.add(cb.equal(root.get("status"), status));
            }
            if (plantId != null) {
                p.add(cb.equal(root.get("destinationPlantId"), plantId));
            }
            if (from != null) {
                p.add(cb.greaterThanOrEqualTo(root.<OffsetDateTime>get("plannedAt"), from));
            }
            if (toExclusive != null) {
                p.add(cb.lessThan(root.<OffsetDateTime>get("plannedAt"), toExclusive));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        var pageable = PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("plannedAt"), Sort.Order.desc("createdAt"), Sort.Order.asc("id")));
        return PageResponse.of(shipments.findAll(spec, pageable), s -> toResponse(s, false));
    }

    // 3. GET /shipments/{id} --------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public ShipmentResponse get(UUID id) {
        return toResponse(shipments.findById(id).orElseThrow(() -> notFound(id)), true);
    }

    // 4. POST /shipments/{id}/vehicle -----------------------------------------------------------------------

    @Transactional
    public ShipmentVehicleResponse assignVehicle(UUID id, AssignVehicleRequest req) {
        Shipment s = lock(id);
        if (s.getStatus() != ShipmentStatus.CREATED) {
            throw new BadRequestException("Vehicle can only be assigned while shipment is CREATED (current: " + s.getStatus() + ")");
        }
        ShipmentVehicle v = new ShipmentVehicle();
        v.setShipmentId(id);
        v.setVehicleId(req.vehicleId());
        v.setDriverName(blankToNull(req.driverName()));
        v.setDriverMobile(blankToNull(req.driverMobile()));
        v.setAssignedAt(OffsetDateTime.now());
        v = vehicles.save(v);

        events.record(id, "VEHICLE_ASSIGNED", v.getAssignedAt(), null, null, JsonPayload.of(
                "vehicleId", v.getVehicleId(),
                "driverName", v.getDriverName(),
                "driverMobile", v.getDriverMobile()));
        return toVehicleResponse(v);
    }

    // 5. POST /shipments/{id}/items -------------------------------------------------------------------------

    @Transactional
    public ShipmentItemResponse addItem(UUID id, AddShipmentItemRequest req) {
        Shipment s = lock(id);
        if (s.getStatus() != ShipmentStatus.CREATED) {
            throw new ConflictException("Items can only be added while shipment is CREATED (current: " + s.getStatus() + ")");
        }
        if (items.existsByShipmentIdAndLotId(id, req.lotId())) {
            throw new ConflictException("Lot " + req.lotId() + " is already on this shipment");
        }
        ShipmentItem item = new ShipmentItem();
        item.setShipmentId(id);
        item.setLotId(req.lotId());
        item.setQuantity(req.quantity());
        item.setUnit(normalizeUnit(req.unit()));
        item = items.save(item);

        events.record(id, "ITEM_ADDED", OffsetDateTime.now(), null, null, JsonPayload.of(
                "lotId", item.getLotId(),
                "quantity", item.getQuantity(),
                "unit", item.getUnit()));
        return toItemResponse(item);
    }

    // 6. POST /shipments/{id}/dispatch ----------------------------------------------------------------------

    @Transactional
    public ShipmentResponse dispatch(UUID id, DispatchRequest req) {
        Shipment s = lock(id);
        requireCoordinatePair(req.latitude(), req.longitude());
        if (s.getStatus() != ShipmentStatus.CREATED) {
            throw new ConflictException("Shipment cannot be dispatched from status " + s.getStatus());
        }
        if (!vehicles.existsByShipmentId(id)) {
            throw new BadRequestException("Assign a vehicle before dispatching");
        }
        if (!items.existsByShipmentId(id)) {
            throw new BadRequestException("Add at least one item before dispatching");
        }
        OffsetDateTime at = req.dispatchedAt() != null ? req.dispatchedAt() : OffsetDateTime.now();
        s.setDispatchedAt(at);
        s.setStatus(ShipmentStatus.DISPATCHED);
        s = shipments.save(s);

        events.record(id, "DISPATCHED", at, req.latitude(), req.longitude(),
                JsonPayload.of("shipmentNo", s.getShipmentNo()));
        return toResponse(s, true);
    }

    // 7. POST /shipments/{id}/arrive ------------------------------------------------------------------------

    @Transactional
    public ShipmentResponse arrive(UUID id, ArriveRequest req) {
        Shipment s = lock(id);
        requireCoordinatePair(req.latitude(), req.longitude());
        if (s.getStatus() != ShipmentStatus.DISPATCHED && s.getStatus() != ShipmentStatus.IN_TRANSIT) {
            throw new ConflictException("Arrival can only be recorded for a DISPATCHED or IN_TRANSIT shipment (current: " + s.getStatus() + ")");
        }
        OffsetDateTime at = req.arrivedAt() != null ? req.arrivedAt() : OffsetDateTime.now();
        if (s.getDispatchedAt() != null && at.isBefore(s.getDispatchedAt())) {
            throw new BadRequestException("arrivedAt must not be before dispatchedAt");
        }
        s.setArrivedAt(at);
        s.setStatus(ShipmentStatus.ARRIVED);
        s = shipments.save(s);

        events.record(id, "ARRIVED", at, req.latitude(), req.longitude(),
                JsonPayload.of("shipmentNo", s.getShipmentNo()));
        return toResponse(s, true);
    }

    // helpers -----------------------------------------------------------------------------------------------

    private Shipment lock(UUID id) {
        return shipments.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
    }

    private static NotFoundException notFound(UUID id) {
        return new NotFoundException("Shipment not found: " + id);
    }

    private String nextShipmentNo(OffsetDateTime now) {
        long seq = shipments.nextShipmentSequence();
        return String.format("SHP-%s-%06d", now.atZoneSameInstant(ZoneOffset.UTC).toLocalDate().toString().replace("-", ""), seq);
    }

    private static void requireCoordinatePair(BigDecimal lat, BigDecimal lon) {
        if ((lat == null) != (lon == null)) {
            throw new BadRequestException("latitude and longitude must be provided together");
        }
    }

    static String normalizeUnit(String unit) {
        return (unit == null || unit.isBlank()) ? "KG" : unit.trim().toUpperCase();
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private ShipmentResponse toResponse(Shipment s, boolean withDetails) {
        ShipmentVehicleResponse vehicle = null;
        List<ShipmentItemResponse> itemList = null;
        if (withDetails) {
            vehicle = vehicles.findFirstByShipmentIdOrderByAssignedAtDesc(s.getId()).map(ShipmentService::toVehicleResponse).orElse(null);
            itemList = items.findByShipmentId(s.getId()).stream().map(ShipmentService::toItemResponse).toList();
        }
        return new ShipmentResponse(s.getId(), s.getShipmentNo(), s.getSourceLocationId(), s.getDestinationPlantId(),
                s.getPlannedAt(), s.getDispatchedAt(), s.getArrivedAt(), s.getStatus().name(), s.getCreatedAt(),
                vehicle, itemList);
    }

    private static ShipmentVehicleResponse toVehicleResponse(ShipmentVehicle v) {
        return new ShipmentVehicleResponse(v.getId(), v.getShipmentId(), v.getVehicleId(),
                v.getDriverName(), v.getDriverMobile(), v.getAssignedAt());
    }

    private static ShipmentItemResponse toItemResponse(ShipmentItem i) {
        return new ShipmentItemResponse(i.getId(), i.getShipmentId(), i.getLotId(), i.getQuantity(), i.getUnit());
    }
}
