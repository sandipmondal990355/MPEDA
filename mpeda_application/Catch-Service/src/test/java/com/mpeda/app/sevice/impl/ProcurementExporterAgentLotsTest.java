package com.mpeda.app.sevice.impl;

import com.mpeda.app.controller.ProcurementController;
import com.mpeda.app.dto.procurement.AgentDailyLotsResponse;
import com.mpeda.app.entity.Logistics;
import com.mpeda.app.entity.Procurement;
import com.mpeda.app.enums.TransportationStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.mapper.ProcurementMapper;
import com.mpeda.app.repository.CatchRecordRepository;
import com.mpeda.app.repository.LogisticsRepository;
import com.mpeda.app.repository.ProcurementCancellationRepository;
import com.mpeda.app.repository.ProcurementRepository;
import com.mpeda.app.sevice.ProcurementEmailService;
import com.mpeda.app.sevice.ProcurementLookupService;
import com.mpeda.app.sevice.ProcurementService;
import com.mpeda.app.sevice.SpeciesLookupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcurementExporterAgentLotsTest {

    @Mock
    private ProcurementRepository procurementRepository;
    @Mock
    private ProcurementCancellationRepository procurementCancellationRepository;
    @Mock
    private CatchRecordRepository catchRepository;
    @Mock
    private ProcurementMapper procurementMapper;
    @Mock
    private SpeciesLookupService speciesLookupService;
    @Mock
    private ProcurementLookupService procurementLookupService;
    @Mock
    private ProcurementEmailService procurementEmailService;
    @Mock
    private LogisticsRepository logisticsRepository;

    private ProcurementServiceImpl service;
    private Clock fixedClock;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(Instant.parse("2026-12-23T10:00:00Z"), ZoneOffset.UTC);
        service = new ProcurementServiceImpl(
                procurementRepository,
                procurementCancellationRepository,
                catchRepository,
                procurementMapper,
                speciesLookupService,
                procurementLookupService,
                procurementEmailService,
                logisticsRepository,
                fixedClock
        );
    }

    @Test
    void getTodayLotsByExporterAndAgent_throwsWhenNotLinked() {
        UUID exporterId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();

        when(procurementLookupService.isExporterLinkedToAgent(exporterId, agentId)).thenReturn(false);

        assertThrows(BadRequestException.class,
                () -> service.getTodayLotsByExporterAndAgent(exporterId, agentId, LocalDate.of(2026, 12, 23)));
    }

    @Test
    void getTodayLotsByExporterAndAgent_returnsProcurementAndLatestTransportationStatuses() {
        UUID exporterId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 23);

        Procurement lot1 = new Procurement();
        lot1.setId(UUID.randomUUID());
        lot1.setLotId("LOT-20261223-AAA11111");
        lot1.setVesselId(vesselId);
        lot1.setTripId(tripId);
        lot1.setSpeciesId(speciesId);
        lot1.setSellerId(sellerId);
        lot1.setBuyerId(agentId);
        lot1.setActualWeight(new BigDecimal("500.000"));
        lot1.setStatus("VESSEL_OPERATOR_CONFIRMED");
        lot1.setCreatedAt(OffsetDateTime.parse("2026-12-23T08:00:00Z"));

        Procurement lot2 = new Procurement();
        lot2.setId(UUID.randomUUID());
        lot2.setLotId("LOT-20261223-BBB22222");
        lot2.setVesselId(vesselId);
        lot2.setTripId(tripId);
        lot2.setSpeciesId(speciesId);
        lot2.setSellerId(sellerId);
        lot2.setBuyerId(agentId);
        lot2.setActualWeight(new BigDecimal("300.000"));
        lot2.setStatus("AGENT_CONFIRMED");
        lot2.setCreatedAt(OffsetDateTime.parse("2026-12-23T09:00:00Z"));

        Logistics newestAssigned = new Logistics();
        newestAssigned.setLots(List.of("LOT-20261223-AAA11111"));
        newestAssigned.setStatus(TransportationStatus.ASSIGNED);

        Logistics olderCanceled = new Logistics();
        olderCanceled.setLots(List.of("LOT-20261223-AAA11111"));
        olderCanceled.setStatus(TransportationStatus.CANCELED);

        when(procurementLookupService.isExporterLinkedToAgent(exporterId, agentId)).thenReturn(true);
        when(procurementRepository.findTodayLotsByAgent(eq(agentId), any(), any()))
                .thenReturn(List.of(lot1, lot2));
        when(procurementLookupService.findVesselsByIds(any())).thenReturn(Map.of());
        when(procurementLookupService.findTripsByIds(any())).thenReturn(Map.of());
        when(procurementLookupService.findUsersByIds(any())).thenReturn(Map.of());
        when(speciesLookupService.findSpeciesNamesByIds(any())).thenReturn(Map.of(speciesId, "Yellowfin Tuna"));
        when(logisticsRepository.findLatestByAgentIdAndLotIds(eq(agentId), anyString()))
                .thenReturn(List.of(newestAssigned, olderCanceled));

        AgentDailyLotsResponse response = service.getTodayLotsByExporterAndAgent(exporterId, agentId, date);

        assertEquals(2, response.getTotalLots());
        assertEquals("VESSEL_OPERATOR_CONFIRMED", response.getLots().get(0).getStatus());
        assertEquals("ASSIGNED", response.getLots().get(0).getTransportationStatus());
        assertEquals("AGENT_CONFIRMED", response.getLots().get(1).getStatus());
        assertEquals("NOT_ASSIGNED", response.getLots().get(1).getTransportationStatus());
    }

    @Test
    void controllerDelegatesToService() {
        ProcurementService mockService = org.mockito.Mockito.mock(ProcurementService.class);
        ProcurementController controller = new ProcurementController(mockService);
        UUID exporterId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 23);
        AgentDailyLotsResponse expected = AgentDailyLotsResponse.builder().agentId(agentId).totalLots(0).build();

        when(mockService.getTodayLotsByExporterAndAgent(exporterId, agentId, date)).thenReturn(expected);

        ResponseEntity<AgentDailyLotsResponse> res = controller.getTodayLotsByExporterAndAgent(exporterId, agentId, date);
        assertEquals(200, res.getStatusCode().value());
        assertEquals(expected, res.getBody());
    }
}
