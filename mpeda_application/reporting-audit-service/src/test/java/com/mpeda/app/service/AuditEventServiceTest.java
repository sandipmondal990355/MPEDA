package com.mpeda.app.service;

import com.mpeda.app.dto.AuditActor;
import com.mpeda.app.dto.AuditEventResponse;
import com.mpeda.app.dto.RecordAuditEventRequest;
import com.mpeda.app.entity.AuditEvent;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.NotFoundException;
import com.mpeda.app.repository.AuditEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class AuditEventServiceTest {

    AuditEventRepository repo = mock(AuditEventRepository.class);
    AuditEventService service = new AuditEventService(repo);
    UUID entityId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(repo.save(any(AuditEvent.class))).thenAnswer(inv -> {
            AuditEvent e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            return e;
        });
    }

    private AuditEvent stored(UUID id) {
        AuditEvent e = new AuditEvent();
        e.setId(id);
        e.setActorType("USER");
        e.setAction("CREATED");
        e.setEntityType("CATCH_RECORD");
        e.setEntityId(entityId);
        e.setCorrelationId("c-1");
        return e;
    }

    private RecordAuditEventRequest request(String correlationId, String ip) {
        return new RecordAuditEventRequest(new AuditActor(UUID.randomUUID(), "user"), " created ", "catch_record",
                entityId, null, Map.of("quantity", 5), correlationId, ip);
    }

    @Test
    void recordNormalizesAndStores() {
        var result = service.record(request("c-1", "10.1.1.1"), "127.0.0.1");

        assertTrue(result.created());
        AuditEventResponse r = result.event();
        assertEquals("CREATED", r.action());
        assertEquals("CATCH_RECORD", r.entityType());
        assertEquals("USER", r.actorType());
        assertEquals("{\"quantity\":5}", r.afterData());
        assertNull(r.beforeData());
        assertEquals("10.1.1.1", r.ipAddress());
        assertNotNull(r.id());
    }

    @Test
    void recordReplayReturnsExistingEvent() {
        UUID existingId = UUID.randomUUID();
        when(repo.findByCorrelationIdAndActionAndEntityTypeAndEntityId("c-1", "CREATED", "CATCH_RECORD", entityId))
                .thenReturn(Optional.of(stored(existingId)));

        var result = service.record(request("c-1", null), "127.0.0.1");

        assertFalse(result.created());
        assertEquals(existingId, result.event().id());
        verify(repo, never()).save(any());
    }

    @Test
    void concurrentDuplicateFallsBackToStoredEvent() {
        UUID existingId = UUID.randomUUID();
        when(repo.findByCorrelationIdAndActionAndEntityTypeAndEntityId(any(), any(), any(), any()))
                .thenReturn(Optional.empty(), Optional.of(stored(existingId)));
        when(repo.save(any(AuditEvent.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        var result = service.record(request("c-1", null), "127.0.0.1");

        assertFalse(result.created());
        assertEquals(existingId, result.event().id());
    }

    @Test
    void withoutCorrelationIdNoLookupIsDone() {
        service.record(request(null, null), "127.0.0.1");
        verify(repo, never()).findByCorrelationIdAndActionAndEntityTypeAndEntityId(any(), any(), any(), any());
    }

    @Test
    void invalidExplicitIpIs400ButBadCallerIpIsIgnored() {
        assertThrows(BadRequestException.class, () -> service.record(request("c", "not-an-ip"), "127.0.0.1"));
        assertNull(AuditEventService.resolveIp(null, "weird"));
        assertEquals("127.0.0.1", AuditEventService.resolveIp(null, "127.0.0.1"));
    }

    @Test
    void timelineEmptyIs404() {
        when(repo.findByEntityTypeAndEntityId(eq("CATCH_RECORD"), eq(entityId), any())).thenReturn(List.of());
        assertThrows(NotFoundException.class, () -> service.timeline("catch_record", entityId));
    }

    @Test
    void timelineMapsEvents() {
        when(repo.findByEntityTypeAndEntityId(eq("CATCH_RECORD"), eq(entityId), any())).thenReturn(List.of(stored(UUID.randomUUID())));
        assertEquals(1, service.timeline("catch_record", entityId).size());
    }

    @Test
    void searchRejectsInvertedDates() {
        assertThrows(BadRequestException.class, () -> service.search(null, null, null,
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1), 0, 20));
    }
}
