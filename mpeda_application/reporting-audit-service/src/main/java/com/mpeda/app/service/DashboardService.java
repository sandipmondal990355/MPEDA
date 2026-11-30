package com.mpeda.app.service;

import com.mpeda.app.dto.DashboardSummary;
import com.mpeda.app.entity.DashboardSnapshot;
import com.mpeda.app.repository.DashboardQueryRepository;
import com.mpeda.app.repository.DashboardSnapshotRepository;
import com.mpeda.app.util.DateRange;
import com.mpeda.app.util.JsonPayload;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
public class DashboardService {

    private final DashboardQueryRepository dashboard;
    private final DashboardSnapshotRepository snapshots;

    public DashboardService(DashboardQueryRepository dashboard, DashboardSnapshotRepository snapshots) {
        this.dashboard = dashboard;
        this.snapshots = snapshots;
    }

    /**
     * Live metrics for the range (default: last 30 days). When called without explicit dates the result is also
     * stored as today's row in dashboard_snapshots (one row per day, replaced on each call).
     */
    public DashboardSummary summary(LocalDate dateFrom, LocalDate dateTo) {
        boolean defaultWindow = dateFrom == null && dateTo == null;
        DateRange r = DateRange.optionalWithDefaults(dateFrom, dateTo);
        var from = r.from();
        var to = r.toExclusive();

        DashboardSummary s = new DashboardSummary(
                r.dateFrom(), r.dateTo(), OffsetDateTime.now(),
                dashboard.totalEvents(from, to),
                dashboard.distinctActors(from, to),
                dashboard.eventsByAction(from, to),
                dashboard.eventsByEntityType(from, to),
                dashboard.reportRunsByStatus(from, to),
                dashboard.catchRecords(from, to),
                dashboard.totalCatchQuantity(from, to),
                dashboard.procurements(from, to),
                dashboard.transportEvents(from, to),
                dashboard.mpedaSubmissionsByStatus(from, to));

        if (defaultWindow) {
            LocalDate today = LocalDate.now(ZoneOffset.UTC);
            DashboardSnapshot snap = snapshots.findBySnapshotDate(today).orElseGet(() -> {
                DashboardSnapshot n = new DashboardSnapshot();
                n.setSnapshotDate(today);
                return n;
            });
            snap.setMetricsJson(JsonPayload.toJson(s.metrics()));
            snapshots.save(snap);
        }
        return s;
    }
}
