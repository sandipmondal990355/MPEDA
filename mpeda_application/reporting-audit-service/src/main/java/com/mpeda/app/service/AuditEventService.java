package com.mpeda.app.service;

import com.mpeda.app.dto.AuditEventResponse;
import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.RecordAuditEventRequest;
import com.mpeda.app.entity.AuditEvent;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.NotFoundException;
import com.mpeda.app.repository.AuditEventRepository;
import com.mpeda.app.util.DateRange;
import com.mpeda.app.util.IpAddresses;
import com.mpeda.app.util.JsonPayload;
import jakarta.persistence.criteria.Predicate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuditEventService {

    static final int TIMELINE_LIMIT = 1000;

    private final AuditEventRepository events;

    public AuditEventService(AuditEventRepository events) {
        this.events = events;
    }

    /** {@code created=false} means an identical event (same correlationId/action/entity) already existed. */
    public record RecordResult(AuditEventResponse event, boolean created) {
    }

    // 1. POST /audit/events ---------------------------------------------------------------------------------

    public RecordResult record(RecordAuditEventRequest req, String callerIp) {
        String action = normalize(req.action());
        String entityType = normalize(req.entityType());
        String actorType = normalize(req.actor().type());
        if (action == null || entityType == null || actorType == null) {
            throw new BadRequestException("actor.type, action and entityType must not be blank");
        }
        String correlationId = req.correlationId() == null || req.correlationId().isBlank() ? null : req.correlationId().trim();

        // idempotency: the same correlationId + action + entity is stored only once
        if (correlationId != null) {
            Optional<AuditEvent> existing = events.findByCorrelationIdAndActionAndEntityTypeAndEntityId(
                    correlationId, action, entityType, req.entityId());
            if (existing.isPresent()) {
                return new RecordResult(toResponse(existing.get()), false);
            }
        }

        AuditEvent e = new AuditEvent();
        e.setActorUserId(req.actor().id());
        e.setActorType(actorType);
        e.setAction(action);
        e.setEntityType(entityType);
        e.setEntityId(req.entityId());
        e.setBeforeData(req.beforeData() == null ? null : JsonPayload.toJson(req.beforeData()));
        e.setAfterData(req.afterData() == null ? null : JsonPayload.toJson(req.afterData()));
        e.setCorrelationId(correlationId);
        e.setIpAddress(resolveIp(req.ipAddress(), callerIp));
        try {
            return new RecordResult(toResponse(events.save(e)), true);
        } catch (DataIntegrityViolationException race) {
            // two identical requests arrived at the same time; the unique index let only one in
            if (correlationId != null) {
                Optional<AuditEvent> existing = events.findByCorrelationIdAndActionAndEntityTypeAndEntityId(
                        correlationId, action, entityType, req.entityId());
                if (existing.isPresent()) {
                    return new RecordResult(toResponse(existing.get()), false);
                }
            }
            throw race;
        }
    }

    // 2. GET /audit/events ----------------------------------------------------------------------------------

    public PageResponse<AuditEventResponse> search(String entityType, UUID entityId, UUID actorId,
                                                   LocalDate dateFrom, LocalDate dateTo, int page, int size) {
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw new BadRequestException("dateFrom must not be after dateTo");
        }
        String type = normalize(entityType);
        OffsetDateTime from = DateRange.startOf(dateFrom);
        OffsetDateTime toExclusive = DateRange.endExclusiveOf(dateTo);

        Specification<AuditEvent> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (type != null) {
                p.add(cb.equal(root.get("entityType"), type));
            }
            if (entityId != null) {
                p.add(cb.equal(root.get("entityId"), entityId));
            }
            if (actorId != null) {
                p.add(cb.equal(root.get("actorUserId"), actorId));
            }
            if (from != null) {
                p.add(cb.greaterThanOrEqualTo(root.<OffsetDateTime>get("eventTime"), from));
            }
            if (toExclusive != null) {
                p.add(cb.lessThan(root.<OffsetDateTime>get("eventTime"), toExclusive));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Order.desc("eventTime"), Sort.Order.asc("id")));
        Page<AuditEvent> result = events.findAll(spec, pageable);
        return PageResponse.of(result.getContent().stream().map(AuditEventService::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }

    // 10. GET /audit/entity/{entityType}/{entityId} ---------------------------------------------------------

    public List<AuditEventResponse> timeline(String entityType, UUID entityId) {
        String type = normalize(entityType);
        if (type == null) {
            throw new BadRequestException("entityType must not be blank");
        }
        var pageable = PageRequest.of(0, TIMELINE_LIMIT, Sort.by(Sort.Order.asc("eventTime"), Sort.Order.asc("id")));
        List<AuditEvent> list = events.findByEntityTypeAndEntityId(type, entityId, pageable);
        if (list.isEmpty()) {
            throw new NotFoundException("No audit events for " + type + " " + entityId);
        }
        return list.stream().map(AuditEventService::toResponse).toList();
    }

    // helpers -----------------------------------------------------------------------------------------------

    static AuditEventResponse toResponse(AuditEvent e) {
        return new AuditEventResponse(e.getId(), e.getEventTime(), e.getActorUserId(), e.getActorType(), e.getAction(),
                e.getEntityType(), e.getEntityId(), e.getBeforeData(), e.getAfterData(), e.getCorrelationId(), e.getIpAddress());
    }

    static String normalize(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(Locale.ROOT);
    }

    /** An explicit ipAddress must be valid (400 otherwise); the caller's address is only a best-effort default. */
    static String resolveIp(String explicit, String callerIp) {
        if (explicit != null && !explicit.isBlank()) {
            try {
                return IpAddresses.normalize(explicit);
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("ipAddress is not a valid IPv4/IPv6 address");
            }
        }
        try {
            return IpAddresses.normalize(callerIp);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
