package com.mpeda.app.sevice;

import com.mpeda.app.controller.LogisticsController;
import com.mpeda.app.dto.logistics.AssignTransportationRequest;
import com.mpeda.app.dto.logistics.CreateLogisticLotStatusRequest;
import com.mpeda.app.dto.logistics.LogisticLotStatusResponse;
import com.mpeda.app.dto.logistics.LogisticsLotItem;
import com.mpeda.app.dto.logistics.LogisticsResponse;
import com.mpeda.app.dto.logistics.UpdateLogisticLotStatusRequest;
import com.mpeda.app.entity.LogisticLotStatus;
import com.mpeda.app.entity.Logistics;
import com.mpeda.app.entity.Procurement;
import com.mpeda.app.enums.LogisticsLotStatus;
import com.mpeda.app.enums.TransportationStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.LogisticLotStatusRepository;
import com.mpeda.app.repository.LogisticsRepository;
import com.mpeda.app.repository.ProcurementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LogisticsServiceTest {

    @Mock
    private LogisticsRepository logisticsRepository;
    @Mock
    private LogisticLotStatusRepository logisticLotStatusRepository;
    @Mock
    private ProcurementRepository procurementRepository;
    @Mock
    private ProcurementLookupService procurementLookupService;
    @Mock
    private SpeciesLookupService speciesLookupService;

    private LogisticsService logisticsService;

    @BeforeEach
    void setUp() {
        logisticsService = new LogisticsService(
                logisticsRepository,
                logisticLotStatusRepository,
                procurementRepository,
                procurementLookupService,
                speciesLookupService
        );
    }

    @Test
    void markAsReceived_updatesStatusAndSetsReceivedAt() {
        UUID id = UUID.randomUUID();
        Logistics entity = new Logistics();
        entity.setId(id);
        entity.setExporterId(UUID.randomUUID());
        entity.setExporterName("Oceanic Marine");
        entity.setMobileNumber("9876543210");
        entity.setVehicleId(UUID.randomUUID());
        entity.setRegistrationNumber("KL-07-CD-4521");
        entity.setVehicleDetails("Truck");
        entity.setPlantId(UUID.randomUUID());
        entity.setPlantAddress("Kochi");
        entity.setLots(List.of(new LogisticsLotItem("LOT-1", LogisticsLotStatus.IN_TRANSIT)));
        entity.setAssignedAt(OffsetDateTime.now(ZoneOffset.UTC).minusHours(1));
        entity.setAgentId(UUID.randomUUID());
        entity.setStatus(TransportationStatus.ASSIGNED);

        when(logisticsRepository.findById(id)).thenReturn(Optional.of(entity));
        when(logisticsRepository.save(any(Logistics.class))).thenAnswer(inv -> inv.getArgument(0));

        LogisticsResponse response = logisticsService.markAsReceived(id);

        assertEquals(TransportationStatus.RECEIVED, response.getStatus());
        assertNotNull(response.getReceivedAt());
    }

    @Test
    void markAsReceived_throwsWhenNotFound() {
        UUID id = UUID.randomUUID();
        when(logisticsRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> logisticsService.markAsReceived(id));
    }

    @Test
    void markAsReceived_throwsWhenNotAssigned() {
        UUID id = UUID.randomUUID();
        Logistics entity = new Logistics();
        entity.setId(id);
        entity.setStatus(TransportationStatus.CANCELED);

        when(logisticsRepository.findById(id)).thenReturn(Optional.of(entity));

        assertThrows(BadRequestException.class, () -> logisticsService.markAsReceived(id));
    }

    @Test
    void controllerMarkAsReceived_returnsOk() {
        LogisticsService mockService = mock(LogisticsService.class);
        LogisticsController controller = new LogisticsController(mockService);
        UUID id = UUID.randomUUID();
        LogisticsResponse expected = LogisticsResponse.builder()
                .logisticId(id)
                .status(TransportationStatus.RECEIVED)
                .receivedAt(OffsetDateTime.now(ZoneOffset.UTC))
                .build();

        when(mockService.markAsReceived(id)).thenReturn(expected);

        ResponseEntity<LogisticsResponse> res = controller.markAsReceived(id);
        assertEquals(200, res.getStatusCode().value());
        assertEquals(expected, res.getBody());
    }

    @Test
    void getLogisticsByExporter_enrichesAgentAndLotSpecies() {
        UUID exporterId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();

        Logistics entity = new Logistics();
        entity.setId(UUID.randomUUID());
        entity.setExporterId(exporterId);
        entity.setExporterName("Mkaur Kaur");
        entity.setMobileNumber("8218603511");
        entity.setVehicleId(UUID.randomUUID());
        entity.setRegistrationNumber("KL-07-CD-4521");
        entity.setVehicleDetails("Truck");
        entity.setPlantId(UUID.randomUUID());
        entity.setPlantAddress("Kochi");
        entity.setLots(List.of(new LogisticsLotItem("LOT-20261229-E1FA9052", LogisticsLotStatus.IN_TRANSIT)));
        entity.setAssignedAt(OffsetDateTime.parse("2026-12-29T06:18:31Z"));
        entity.setAgentId(agentId);
        entity.setStatus(TransportationStatus.ASSIGNED);

        Procurement procurement = new Procurement();
        procurement.setLotId("LOT-20261229-E1FA9052");
        procurement.setSpeciesId(speciesId);

        when(logisticsRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(entity));
        when(procurementLookupService.findUsersByIds(Set.of(agentId)))
                .thenReturn(Map.of(agentId, Map.of("id", agentId, "fullName", "Akash Kamble")));
        when(procurementRepository.findByLotIdIn(Set.of("LOT-20261229-E1FA9052")))
                .thenReturn(List.of(procurement));
        when(speciesLookupService.findSpeciesNamesByIds(Set.of(speciesId)))
                .thenReturn(Map.of(speciesId, "Bombay duck"));

        List<LogisticsResponse> result = logisticsService.getLogisticsByExporter(
                exporterId, agentId, TransportationStatus.ASSIGNED, LocalDate.of(2026, 12, 29));

        assertEquals(1, result.size());
        assertEquals("Akash Kamble", result.get(0).getAgent().get("fullName"));
        assertEquals(1, result.get(0).getLotDetails().size());
        assertEquals("LOT-20261229-E1FA9052", result.get(0).getLotDetails().get(0).lotId());
        assertEquals(speciesId, result.get(0).getLotDetails().get(0).speciesId());
        assertEquals("Bombay duck", result.get(0).getLotDetails().get(0).speciesName());
    }

    @Test
    void controllerGetLogisticsByExporter_returnsOk() {
        LogisticsService mockService = mock(LogisticsService.class);
        LogisticsController controller = new LogisticsController(mockService);
        UUID exporterId = UUID.randomUUID();
        LogisticsResponse item = LogisticsResponse.builder().exporterId(exporterId).build();

        when(mockService.getLogisticsByExporter(exporterId, null, null, null)).thenReturn(List.of(item));

        ResponseEntity<List<LogisticsResponse>> res = controller.getLogisticsByExporter(exporterId, null, null, null);
        assertEquals(200, res.getStatusCode().value());
        assertEquals(1, res.getBody().size());
    }

    @Test
    void assignTransportation_defaultsLotStatusToInTransit() {
        AssignTransportationRequest request = AssignTransportationRequest.builder()
                .exporterId(UUID.randomUUID())
                .exporterName("Oceanic Marine")
                .mobileNumber("9876543210")
                .vehicleId(UUID.randomUUID())
                .registrationNumber("KL-07-CD-4521")
                .vehicleDetails("Truck")
                .plantId(UUID.randomUUID())
                .plantAddress("Kochi")
                .lots(List.of(new LogisticsLotItem("LOT-20261209-301DA56D", null)))
                .agentId(UUID.randomUUID())
                .build();

        when(logisticsRepository.save(any(Logistics.class))).thenAnswer(inv -> {
            Logistics saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        LogisticsResponse response = logisticsService.assignTransportation(request);

        assertEquals(TransportationStatus.ASSIGNED, response.getStatus());
        assertEquals(1, response.getLots().size());
        assertEquals("LOT-20261209-301DA56D", response.getLots().get(0).getLotId());
        assertEquals(LogisticsLotStatus.IN_TRANSIT, response.getLots().get(0).getStatus());
    }

    @Test
    void assignTransportation_throwsConflictWhenLotAlreadyAssigned() {
        AssignTransportationRequest request = AssignTransportationRequest.builder()
                .exporterId(UUID.randomUUID())
                .exporterName("Oceanic Marine")
                .mobileNumber("9876543210")
                .vehicleId(UUID.randomUUID())
                .registrationNumber("KL-07-CD-4521")
                .vehicleDetails("Truck")
                .plantId(UUID.randomUUID())
                .plantAddress("Kochi")
                .lots(List.of(new LogisticsLotItem("LOT-20261209-301DA56D", LogisticsLotStatus.IN_TRANSIT)))
                .agentId(UUID.randomUUID())
                .build();

        Logistics existing = new Logistics();
        existing.setId(UUID.randomUUID());
        existing.setStatus(TransportationStatus.ASSIGNED);
        existing.setLots(List.of(new LogisticsLotItem("LOT-20261209-301DA56D", LogisticsLotStatus.IN_TRANSIT)));

        when(logisticsRepository.findActiveByLotIds("LOT-20261209-301DA56D"))
                .thenReturn(List.of(existing));

        assertThrows(ConflictException.class, () -> logisticsService.assignTransportation(request));
    }

    @Test
    void createLotStatuses_savesRowsAndUpdatesLogisticsLots() {
        UUID logisticId = UUID.randomUUID();
        UUID exporterId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();

        Logistics logistics = new Logistics();
        logistics.setId(logisticId);
        logistics.setExporterId(exporterId);
        logistics.setAgentId(agentId);
        logistics.setLots(List.of(
                new LogisticsLotItem("LOT-1", LogisticsLotStatus.IN_TRANSIT),
                new LogisticsLotItem("LOT-2", LogisticsLotStatus.IN_TRANSIT)
        ));

        CreateLogisticLotStatusRequest request = CreateLogisticLotStatusRequest.builder()
                .logisticId(logisticId)
                .lots(List.of(
                        CreateLogisticLotStatusRequest.LotStatusEntry.builder()
                                .lotId("LOT-1")
                                .acceptedQuantity(new BigDecimal("120.500"))
                                .status(LogisticsLotStatus.EXPORTER_ACCEPTED)
                                .build(),
                        CreateLogisticLotStatusRequest.LotStatusEntry.builder()
                                .lotId("LOT-2")
                                .acceptedQuantity(new BigDecimal("80.000"))
                                .status(LogisticsLotStatus.AGENT_ACCEPTED)
                                .build()
                ))
                .build();

        when(logisticsRepository.findById(logisticId)).thenReturn(Optional.of(logistics));
        when(logisticLotStatusRepository.findByLotIdIn(Set.of("LOT-1", "LOT-2")))
                .thenReturn(List.of());
        when(logisticLotStatusRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(logisticsRepository.save(any(Logistics.class))).thenAnswer(inv -> inv.getArgument(0));

        List<LogisticLotStatusResponse> responses = logisticsService.createLotStatuses(request);

        assertEquals(2, responses.size());
        assertEquals(exporterId, responses.get(0).getExporterId());
        assertEquals(agentId, responses.get(0).getAgentId());
        assertEquals(LogisticsLotStatus.EXPORTER_ACCEPTED, responses.get(0).getStatus());
        assertNotNull(responses.get(0).getAcceptedAt());
        assertEquals(LogisticsLotStatus.AGENT_ACCEPTED, responses.get(1).getStatus());
        assertNotNull(responses.get(1).getApprovedAt());
        assertEquals(LogisticsLotStatus.EXPORTER_ACCEPTED, logistics.getLots().get(0).getStatus());
        assertEquals(LogisticsLotStatus.AGENT_ACCEPTED, logistics.getLots().get(1).getStatus());
    }

    @Test
    void createLotStatuses_throwsConflictWhenLotAlreadyExistsGlobally() {
        UUID logisticId = UUID.randomUUID();
        Logistics logistics = new Logistics();
        logistics.setId(logisticId);
        logistics.setExporterId(UUID.randomUUID());
        logistics.setAgentId(UUID.randomUUID());
        logistics.setLots(List.of(new LogisticsLotItem("LOT-1", LogisticsLotStatus.IN_TRANSIT)));

        LogisticLotStatus existing = new LogisticLotStatus();
        existing.setLogisticId(UUID.randomUUID());
        existing.setLotId("LOT-1");

        CreateLogisticLotStatusRequest request = CreateLogisticLotStatusRequest.builder()
                .logisticId(logisticId)
                .lots(List.of(CreateLogisticLotStatusRequest.LotStatusEntry.builder()
                        .lotId("LOT-1")
                        .status(LogisticsLotStatus.EXPORTER_ACCEPTED)
                        .build()))
                .build();

        when(logisticsRepository.findById(logisticId)).thenReturn(Optional.of(logistics));
        when(logisticLotStatusRepository.findByLotIdIn(Set.of("LOT-1")))
                .thenReturn(List.of(existing));

        assertThrows(ConflictException.class, () -> logisticsService.createLotStatuses(request));
    }

    @Test
    void createLotStatuses_throwsBadRequestWhenLotNotInLogistics() {
        UUID logisticId = UUID.randomUUID();
        Logistics logistics = new Logistics();
        logistics.setId(logisticId);
        logistics.setExporterId(UUID.randomUUID());
        logistics.setAgentId(UUID.randomUUID());
        logistics.setLots(List.of(new LogisticsLotItem("LOT-1", LogisticsLotStatus.IN_TRANSIT)));

        CreateLogisticLotStatusRequest request = CreateLogisticLotStatusRequest.builder()
                .logisticId(logisticId)
                .lots(List.of(CreateLogisticLotStatusRequest.LotStatusEntry.builder()
                        .lotId("LOT-OTHER")
                        .status(LogisticsLotStatus.EXPORTER_ACCEPTED)
                        .build()))
                .build();

        when(logisticsRepository.findById(logisticId)).thenReturn(Optional.of(logistics));

        assertThrows(BadRequestException.class, () -> logisticsService.createLotStatuses(request));
    }

    @Test
    void updateLotStatus_updatesStatusApprovedAtAndLogisticsLots() {
        UUID id = UUID.randomUUID();
        UUID logisticId = UUID.randomUUID();

        LogisticLotStatus existing = new LogisticLotStatus();
        existing.setId(id);
        existing.setLogisticId(logisticId);
        existing.setExporterId(UUID.randomUUID());
        existing.setAgentId(UUID.randomUUID());
        existing.setLotId("LOT-1");
        existing.setStatus(LogisticsLotStatus.EXPORTER_ACCEPTED);
        existing.setAcceptedAt(OffsetDateTime.now(ZoneOffset.UTC).minusHours(1));

        Logistics logistics = new Logistics();
        logistics.setId(logisticId);
        logistics.setLots(List.of(new LogisticsLotItem("LOT-1", LogisticsLotStatus.EXPORTER_ACCEPTED)));

        UpdateLogisticLotStatusRequest request = UpdateLogisticLotStatusRequest.builder()
                .status(LogisticsLotStatus.AGENT_ACCEPTED)
                .build();

        when(logisticLotStatusRepository.findByLotId("LOT-1")).thenReturn(Optional.of(existing));
        when(logisticLotStatusRepository.save(any(LogisticLotStatus.class))).thenAnswer(inv -> inv.getArgument(0));
        when(logisticsRepository.findById(logisticId)).thenReturn(Optional.of(logistics));
        when(logisticsRepository.save(any(Logistics.class))).thenAnswer(inv -> inv.getArgument(0));

        LogisticLotStatusResponse response = logisticsService.updateLotStatus("LOT-1", request);

        assertEquals(LogisticsLotStatus.AGENT_ACCEPTED, response.getStatus());
        assertNotNull(response.getApprovedAt());
        assertEquals(LogisticsLotStatus.AGENT_ACCEPTED, logistics.getLots().get(0).getStatus());
    }

    @Test
    void updateLotStatus_throwsNotFoundWhenMissing() {
        UpdateLogisticLotStatusRequest request = UpdateLogisticLotStatusRequest.builder()
                .status(LogisticsLotStatus.AGENT_ACCEPTED)
                .build();

        when(logisticLotStatusRepository.findByLotId("LOT-MISSING")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> logisticsService.updateLotStatus("LOT-MISSING", request));
    }
}
