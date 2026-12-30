package com.mpeda.app.sevice.impl;

import com.mpeda.app.controller.ProcurementController;
import com.mpeda.app.dto.logistics.LogisticsLotItem;
import com.mpeda.app.dto.procurement.AgentDailyLotsResponse;
import com.mpeda.app.dto.procurement.ExporterDailyLotsResponse;
import com.mpeda.app.dto.procurement.ExporterSegregatedLotsResponse;
import com.mpeda.app.entity.Logistics;
import com.mpeda.app.entity.Procurement;
import com.mpeda.app.enums.LogisticsLotStatus;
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
import static org.junit.jupiter.api.Assertions.assertNull;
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
        newestAssigned.setLots(List.of(new LogisticsLotItem("LOT-20261223-AAA11111", LogisticsLotStatus.IN_TRANSIT)));
        newestAssigned.setStatus(TransportationStatus.ASSIGNED);

        Logistics olderCanceled = new Logistics();
        olderCanceled.setLots(List.of(new LogisticsLotItem("LOT-20261223-AAA11111", LogisticsLotStatus.IN_TRANSIT)));
        olderCanceled.setStatus(TransportationStatus.CANCELED);

        when(procurementLookupService.isExporterLinkedToAgent(exporterId, agentId)).thenReturn(true);
        when(procurementRepository.findTodayLotsByAgent(eq(agentId), any(), any()))
                .thenReturn(List.of(lot1, lot2));
        when(procurementLookupService.findVesselsByIds(any())).thenReturn(Map.of());
        when(procurementLookupService.findTripsByIds(any())).thenReturn(Map.of());
        when(procurementLookupService.findUsersByIds(any())).thenReturn(Map.of());
        when(speciesLookupService.findSpeciesNamesByIds(any())).thenReturn(Map.of(speciesId, "Yellowfin Tuna"));
        when(logisticsRepository.findLatestByAgentIdsAndLotIds(eq(List.of(agentId)), anyString()))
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

    @Test
    void getTodayLotsByExporter_returnsEmptyWhenNoAgentsLinked() {
        UUID exporterId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 24);

        when(procurementLookupService.findAgentIdsByExporterId(exporterId)).thenReturn(List.of());
        when(procurementLookupService.findUsersByIds(any())).thenReturn(Map.of());

        ExporterDailyLotsResponse response = service.getTodayLotsByExporter(exporterId, date);

        assertEquals(exporterId, response.getExporterId());
        assertEquals(0, response.getTotalAgents());
        assertEquals(0, response.getTotalLots());
    }

    @Test
    void getTodayLotsByExporter_aggregatesLotsAcrossAllLinkedAgents() {
        UUID exporterId = UUID.randomUUID();
        UUID agent1 = UUID.randomUUID();
        UUID agent2 = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 24);

        Procurement lotA = new Procurement();
        lotA.setId(UUID.randomUUID());
        lotA.setLotId("LOT-20261224-AAA11111");
        lotA.setBuyerId(agent1);
        lotA.setSpeciesId(speciesId);
        lotA.setActualWeight(new BigDecimal("400.000"));
        lotA.setStatus("VESSEL_OPERATOR_CONFIRMED");
        lotA.setCreatedAt(OffsetDateTime.parse("2026-12-24T08:00:00Z"));

        Procurement lotB = new Procurement();
        lotB.setId(UUID.randomUUID());
        lotB.setLotId("LOT-20261224-BBB22222");
        lotB.setBuyerId(agent2);
        lotB.setSpeciesId(speciesId);
        lotB.setActualWeight(new BigDecimal("250.000"));
        lotB.setStatus("AGENT_CONFIRMED");
        lotB.setCreatedAt(OffsetDateTime.parse("2026-12-24T09:00:00Z"));

        Logistics logistics = new Logistics();
        logistics.setLots(List.of(new LogisticsLotItem("LOT-20261224-AAA11111", LogisticsLotStatus.IN_TRANSIT)));
        logistics.setStatus(TransportationStatus.RECEIVED);

        when(procurementLookupService.findAgentIdsByExporterId(exporterId)).thenReturn(List.of(agent1, agent2));
        when(procurementRepository.findTodayLotsByAgents(eq(List.of(agent1, agent2)), any(), any()))
                .thenReturn(List.of(lotA, lotB));
        when(procurementLookupService.findUsersByIds(any())).thenReturn(Map.of());
        when(speciesLookupService.findSpeciesNamesByIds(any())).thenReturn(Map.of(speciesId, "Grouper"));
        when(logisticsRepository.findLatestByAgentIdsAndLotIds(eq(List.of(agent1, agent2)), anyString()))
                .thenReturn(List.of(logistics));

        ExporterDailyLotsResponse response = service.getTodayLotsByExporter(exporterId, date);

        assertEquals(2, response.getTotalAgents());
        assertEquals(2, response.getTotalLots());
        assertEquals(new BigDecimal("650.000"), response.getTotalActualWeight());
        assertEquals(agent1, response.getLots().get(0).getAgentId());
        assertEquals("VESSEL_OPERATOR_CONFIRMED", response.getLots().get(0).getStatus());
        assertEquals("RECEIVED", response.getLots().get(0).getTransportationStatus());
        assertEquals(agent2, response.getLots().get(1).getAgentId());
        assertEquals("NOT_ASSIGNED", response.getLots().get(1).getTransportationStatus());
    }

    @Test
    void controllerDelegatesGetTodayLotsByExporter() {
        ProcurementService mockService = org.mockito.Mockito.mock(ProcurementService.class);
        ProcurementController controller = new ProcurementController(mockService);
        UUID exporterId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 24);
        ExporterDailyLotsResponse expected = ExporterDailyLotsResponse.builder()
                .exporterId(exporterId).totalAgents(1).totalLots(0).build();

        when(mockService.getTodayLotsByExporter(exporterId, date)).thenReturn(expected);

        ResponseEntity<ExporterDailyLotsResponse> res = controller.getTodayLotsByExporter(exporterId, date);
        assertEquals(200, res.getStatusCode().value());
        assertEquals(expected, res.getBody());
    }

    @Test
    void getTodayLotsByExporterAndAgent_whenDateIsNull_fetchesAllRecordsAndSetsDateNull() {
        UUID exporterId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();

        Procurement lot = new Procurement();
        lot.setId(UUID.randomUUID());
        lot.setLotId("LOT-20261220-AAA11111");
        lot.setBuyerId(agentId);
        lot.setSpeciesId(speciesId);
        lot.setActualWeight(new BigDecimal("120.000"));
        lot.setStatus("AGENT_CONFIRMED");
        lot.setCreatedAt(OffsetDateTime.parse("2026-12-20T08:00:00Z"));

        when(procurementLookupService.isExporterLinkedToAgent(exporterId, agentId)).thenReturn(true);
        when(procurementRepository.findAllLotsByAgent(agentId)).thenReturn(List.of(lot));
        when(procurementLookupService.findUsersByIds(any())).thenReturn(Map.of());
        when(speciesLookupService.findSpeciesNamesByIds(any())).thenReturn(Map.of(speciesId, "Tuna"));
        when(logisticsRepository.findLatestByAgentIdsAndLotIds(eq(List.of(agentId)), anyString()))
                .thenReturn(List.of());

        AgentDailyLotsResponse response = service.getTodayLotsByExporterAndAgent(exporterId, agentId, null);

        assertNull(response.getDate());
        assertEquals(1, response.getTotalLots());
        assertEquals("LOT-20261220-AAA11111", response.getLots().get(0).getLotId());
    }

    @Test
    void getTodayLotsByExporter_whenDateIsNull_fetchesAllRecordsAndSetsDateNull() {
        UUID exporterId = UUID.randomUUID();
        UUID agent1 = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();

        Procurement lot = new Procurement();
        lot.setId(UUID.randomUUID());
        lot.setLotId("LOT-20261219-BBB22222");
        lot.setBuyerId(agent1);
        lot.setSpeciesId(speciesId);
        lot.setActualWeight(new BigDecimal("200.000"));
        lot.setStatus("VESSEL_OPERATOR_CONFIRMED");
        lot.setCreatedAt(OffsetDateTime.parse("2026-12-19T08:00:00Z"));

        when(procurementLookupService.findAgentIdsByExporterId(exporterId)).thenReturn(List.of(agent1));
        when(procurementRepository.findAllLotsByAgents(List.of(agent1))).thenReturn(List.of(lot));
        when(procurementLookupService.findUsersByIds(any())).thenReturn(Map.of());
        when(speciesLookupService.findSpeciesNamesByIds(any())).thenReturn(Map.of(speciesId, "Grouper"));
        when(logisticsRepository.findLatestByAgentIdsAndLotIds(eq(List.of(agent1)), anyString()))
                .thenReturn(List.of());

        ExporterDailyLotsResponse response = service.getTodayLotsByExporter(exporterId, null);

        assertNull(response.getDate());
        assertEquals(1, response.getTotalLots());
        assertEquals("LOT-20261219-BBB22222", response.getLots().get(0).getLotId());
    }

    @Test
    void getSegregatedLotsByExporter_splitsProcurementAndLogisticLists() {
        UUID exporterId = UUID.randomUUID();
        UUID agent1 = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();

        Procurement lotInLogistics = new Procurement();
        lotInLogistics.setId(UUID.randomUUID());
        lotInLogistics.setLotId("LOT-20261215-AAA11111");
        lotInLogistics.setBuyerId(agent1);
        lotInLogistics.setSpeciesId(speciesId);
        lotInLogistics.setActualWeight(new BigDecimal("400.000"));
        lotInLogistics.setStatus("VESSEL_OPERATOR_CONFIRMED");
        lotInLogistics.setCreatedAt(OffsetDateTime.parse("2026-12-15T08:00:00Z"));

        Procurement lotCanceledInLogistics = new Procurement();
        lotCanceledInLogistics.setId(UUID.randomUUID());
        lotCanceledInLogistics.setLotId("LOT-20261215-CCC33333");
        lotCanceledInLogistics.setBuyerId(agent1);
        lotCanceledInLogistics.setSpeciesId(speciesId);
        lotCanceledInLogistics.setActualWeight(new BigDecimal("150.000"));
        lotCanceledInLogistics.setStatus("VESSEL_OPERATOR_CONFIRMED");
        lotCanceledInLogistics.setCreatedAt(OffsetDateTime.parse("2026-12-15T08:30:00Z"));

        Procurement lotOnlyProcurement = new Procurement();
        lotOnlyProcurement.setId(UUID.randomUUID());
        lotOnlyProcurement.setLotId("LOT-20261215-BBB22222");
        lotOnlyProcurement.setBuyerId(agent1);
        lotOnlyProcurement.setSpeciesId(speciesId);
        lotOnlyProcurement.setActualWeight(new BigDecimal("250.000"));
        lotOnlyProcurement.setStatus("AGENT_CONFIRMED");
        lotOnlyProcurement.setCreatedAt(OffsetDateTime.parse("2026-12-15T09:00:00Z"));

        UUID logisticsId = UUID.randomUUID();
        Logistics assigned = new Logistics();
        assigned.setId(logisticsId);
        assigned.setExporterId(exporterId);
        assigned.setExporterName("Mkaur Kaur");
        assigned.setRegistrationNumber("KL-07-CD-4521");
        assigned.setPlantAddress("Kochi");
        assigned.setLots(List.of(new LogisticsLotItem("LOT-20261215-AAA11111", LogisticsLotStatus.IN_TRANSIT)));
        assigned.setStatus(TransportationStatus.ASSIGNED);

        Logistics canceled = new Logistics();
        canceled.setId(UUID.randomUUID());
        canceled.setLots(List.of(new LogisticsLotItem("LOT-20261215-CCC33333", LogisticsLotStatus.IN_TRANSIT)));
        canceled.setStatus(TransportationStatus.CANCELED);

        when(procurementLookupService.findAgentIdsByExporterId(exporterId)).thenReturn(List.of(agent1));
        when(procurementRepository.findAllLotsByAgents(List.of(agent1)))
                .thenReturn(List.of(lotInLogistics, lotCanceledInLogistics, lotOnlyProcurement));
        when(procurementLookupService.findUsersByIds(any())).thenReturn(Map.of());
        when(speciesLookupService.findSpeciesNamesByIds(any())).thenReturn(Map.of(speciesId, "Grouper"));
        when(logisticsRepository.findLatestByAgentIdsAndLotIds(eq(List.of(agent1)), anyString()))
                .thenReturn(List.of(assigned, canceled));

        ExporterSegregatedLotsResponse response = service.getSegregatedLotsByExporter(exporterId, null);

        assertNull(response.getDate());
        assertEquals(3, response.getTotalLots());
        assertEquals(1, response.getTotalProcurementLots());
        assertEquals(2, response.getTotalLogisticLots());
        assertEquals(new BigDecimal("800.000"), response.getTotalActualWeight());

        assertEquals("LOT-20261215-BBB22222", response.getProcurement().get(0).getLotId());
        assertEquals("AGENT_CONFIRMED", response.getProcurement().get(0).getStatus());
        assertNull(response.getProcurement().get(0).getTransportationStatus());
        assertNull(response.getProcurement().get(0).getLogisticId());

        assertEquals("LOT-20261215-AAA11111", response.getLogistic().get(0).getLotId());
        assertEquals("ASSIGNED", response.getLogistic().get(0).getTransportationStatus());
        assertEquals(logisticsId, response.getLogistic().get(0).getLogisticId());
        assertNull(response.getLogistic().get(0).getProcurementId());
        assertEquals("KL-07-CD-4521", response.getLogistic().get(0).getRegistrationNumber());
        assertEquals("Kochi", response.getLogistic().get(0).getPlantAddress());
        assertNull(response.getLogistic().get(0).getStatus());

        assertEquals("LOT-20261215-CCC33333", response.getLogistic().get(1).getLotId());
        assertEquals("CANCELED", response.getLogistic().get(1).getTransportationStatus());
        assertNull(response.getLogistic().get(1).getStatus());
    }

    @Test
    void controllerDelegatesGetSegregatedLotsByExporter() {
        ProcurementService mockService = org.mockito.Mockito.mock(ProcurementService.class);
        ProcurementController controller = new ProcurementController(mockService);
        UUID exporterId = UUID.randomUUID();
        ExporterSegregatedLotsResponse expected = ExporterSegregatedLotsResponse.builder()
                .exporterId(exporterId).totalLots(0).totalProcurementLots(0).totalLogisticLots(0).build();

        when(mockService.getSegregatedLotsByExporter(exporterId, null)).thenReturn(expected);

        ResponseEntity<ExporterSegregatedLotsResponse> res = controller.getSegregatedLotsByExporter(exporterId, null);
        assertEquals(200, res.getStatusCode().value());
        assertEquals(expected, res.getBody());
    }
}
