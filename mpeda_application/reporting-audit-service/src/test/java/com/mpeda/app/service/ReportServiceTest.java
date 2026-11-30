package com.mpeda.app.service;

import com.mpeda.app.dto.ReportResponse;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.NotFoundException;
import com.mpeda.app.entity.ReportDefinition;
import com.mpeda.app.entity.ReportRun;
import com.mpeda.app.entity.TraceabilitySnapshot;
import com.mpeda.app.repository.ReportDefinitionRepository;
import com.mpeda.app.repository.ReportQueryRepository;
import com.mpeda.app.repository.ReportRunRepository;
import com.mpeda.app.repository.TraceabilitySnapshotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ReportServiceTest {

    ReportQueryRepository repo = mock(ReportQueryRepository.class);
    ReportDefinitionRepository definitions = mock(ReportDefinitionRepository.class);
    ReportRunRepository runs = mock(ReportRunRepository.class);
    TraceabilitySnapshotRepository snapshots = mock(TraceabilitySnapshotRepository.class);
    ReportService service = new ReportService(repo, definitions, runs, snapshots);
    UUID runId = UUID.randomUUID();
    LocalDate from = LocalDate.of(2026, 1, 1);
    LocalDate to = LocalDate.of(2026, 1, 31);

    @BeforeEach
    void setUp() {
        ReportDefinition def = new ReportDefinition();
        def.setId(UUID.randomUUID());
        def.setName("Catch report");
        when(definitions.findByReportCodeAndActiveTrue(any())).thenReturn(Optional.of(def));
        when(runs.save(any(ReportRun.class))).thenAnswer(inv -> {
            ReportRun r = inv.getArgument(0);
            r.setId(runId);
            return r;
        });
    }

    private Map<String, Object> row(String species, String qty) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("speciesId", species);
        r.put("quantity", new BigDecimal(qty));
        return r;
    }

    @Test
    void catchReportRequiresDates() {
        assertThrows(BadRequestException.class, () -> service.catchReport(null, null, null, null, null, null));
        verify(runs, never()).save(any());
    }

    @Test
    void unsupportedFormatIs400() {
        assertThrows(BadRequestException.class, () -> service.catchReport(from, to, null, null, "pdf", null));
    }

    @Test
    void catchReportSummarisesAndCompletesRun() {
        when(repo.catchRows(any(), any(), any(), any(), anyInt())).thenReturn(List.of(row("s1", "10.5"), row("s1", "4.5"), row("s2", "1")));

        ReportResponse res = service.catchReport(from, to, null, null, null, null);

        assertEquals(runId, res.runId());
        assertEquals("JSON", res.format());
        assertEquals(3, res.rows().size());
        assertEquals(new BigDecimal("16.0"), res.summary().get("totalQuantity"));
        assertNull(res.csv());
        var captor = org.mockito.ArgumentCaptor.forClass(ReportRun.class);
        verify(runs, times(2)).save(captor.capture());      // RUNNING, then COMPLETED
        assertEquals(ReportService.SYSTEM_USER, captor.getValue().getRequestedBy());
        assertEquals("COMPLETED", captor.getValue().getStatus());
        assertNotNull(captor.getValue().getCompletedAt());
    }

    @Test
    void csvFormatReturnsCsvInsteadOfRows() {
        when(repo.catchRows(any(), any(), any(), any(), anyInt())).thenReturn(List.of(row("s1", "2")));

        ReportResponse res = service.catchReport(from, to, null, null, "CSV", null);

        assertNull(res.rows());
        assertTrue(res.csv().startsWith("eventTime,catchId,vesselId,speciesId,quantity,unit\r\n"));
    }

    @Test
    void moreThanMaxRowsIsTruncated() {
        List<Map<String, Object>> many = new java.util.ArrayList<>();
        for (int i = 0; i <= ReportService.MAX_ROWS; i++) {
            many.add(row("s", "1"));
        }
        when(repo.catchRows(any(), any(), any(), any(), anyInt())).thenReturn(many);

        ReportResponse res = service.catchReport(from, to, null, null, null, null);

        assertTrue(res.truncated());
        assertEquals(ReportService.MAX_ROWS, res.rows().size());
    }

    @Test
    void failedQueryMarksRunFailed() {
        when(repo.catchRows(any(), any(), any(), any(), anyInt())).thenThrow(new IllegalStateException("db down"));
        assertThrows(IllegalStateException.class, () -> service.catchReport(from, to, null, null, null, null));
        var captor = org.mockito.ArgumentCaptor.forClass(ReportRun.class);
        verify(runs, times(2)).save(captor.capture());
        assertEquals("FAILED", captor.getValue().getStatus());
    }

    @Test
    void traceabilityFallsBackToAuditEventsWhenNoSnapshot() {
        when(snapshots.findFirstByLotIdOrderBySnapshotAtDesc(any())).thenReturn(Optional.empty());
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("action", "CREATED");
        when(repo.lotTimeline(any(), anyInt())).thenReturn(List.of(ev));

        ReportResponse res = service.traceability(UUID.randomUUID(), null, null);

        assertEquals("AUDIT_EVENTS", res.summary().get("source"));
        assertNull(res.snapshot());
        assertEquals(1, res.rows().size());
    }

    @Test
    void traceabilityWithoutSnapshotOrEventsIs404AndRecordsNoRun() {
        when(snapshots.findFirstByLotIdOrderBySnapshotAtDesc(any())).thenReturn(Optional.empty());
        when(repo.lotTimeline(any(), anyInt())).thenReturn(List.of());
        assertThrows(NotFoundException.class, () -> service.traceability(UUID.randomUUID(), null, null));
        verify(runs, never()).save(any());
    }

    @Test
    void inactiveDefinitionIs404() {
        when(definitions.findByReportCodeAndActiveTrue("CATCH")).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.catchReport(from, to, null, null, null, null));
    }

    @Test
    void quantityBalanceNeedsNoDates() {
        when(repo.quantityBalanceRows(any(), any(), anyInt())).thenReturn(List.of());
        ReportResponse res = service.quantityBalance(null, null, null, null);
        assertEquals(0, res.rows().size());
    }
}
