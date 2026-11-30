package com.mpeda.app.service;

import com.mpeda.app.dto.LogisticsEventResponse;
import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.entity.LogisticsEvent;
import com.mpeda.app.exception.NotFoundException;
import com.mpeda.app.repository.LogisticsEventRepository;
import com.mpeda.app.repository.ShipmentRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class LogisticsEventService {

    private final LogisticsEventRepository events;
    private final ShipmentRepository shipments;

    public LogisticsEventService(LogisticsEventRepository events, ShipmentRepository shipments) {
        this.events = events;
        this.shipments = shipments;
    }

    /** Appends an audit event; always joins the caller's transaction so state change and event commit together. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UUID shipmentId, String eventType, OffsetDateTime at,
                       BigDecimal latitude, BigDecimal longitude, String payloadJson) {
        LogisticsEvent e = new LogisticsEvent();
        e.setShipmentId(shipmentId);
        e.setEventType(eventType);
        e.setEventAt(at);
        e.setLatitude(latitude);
        e.setLongitude(longitude);
        e.setPayloadJson(payloadJson);
        events.save(e);
    }

    @Transactional(readOnly = true)
    public PageResponse<LogisticsEventResponse> list(UUID shipmentId, int page, int size) {
        if (!shipments.existsById(shipmentId)) {
            throw new NotFoundException("Shipment not found: " + shipmentId);
        }
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "eventAt").and(Sort.by("id")));
        return PageResponse.of(events.findByShipmentId(shipmentId, pageable), LogisticsEventService::toResponse);
    }

    private static LogisticsEventResponse toResponse(LogisticsEvent e) {
        return new LogisticsEventResponse(e.getId(), e.getShipmentId(), e.getEventType(), e.getEventAt(),
                e.getLatitude(), e.getLongitude(), e.getPayloadJson());
    }
}
