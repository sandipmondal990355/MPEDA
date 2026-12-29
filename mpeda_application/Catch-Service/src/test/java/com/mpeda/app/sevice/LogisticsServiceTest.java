package com.mpeda.app.sevice;

import com.mpeda.app.controller.LogisticsController;
import com.mpeda.app.dto.logistics.LogisticsResponse;
import com.mpeda.app.entity.Logistics;
import com.mpeda.app.enums.TransportationStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.LogisticsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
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

    private LogisticsService logisticsService;

    @BeforeEach
    void setUp() {
        logisticsService = new LogisticsService(logisticsRepository);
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
        entity.setLots(List.of("LOT-1"));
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
                .id(id)
                .status(TransportationStatus.RECEIVED)
                .receivedAt(OffsetDateTime.now(ZoneOffset.UTC))
                .build();

        when(mockService.markAsReceived(id)).thenReturn(expected);

        ResponseEntity<LogisticsResponse> res = controller.markAsReceived(id);
        assertEquals(200, res.getStatusCode().value());
        assertEquals(expected, res.getBody());
    }
}
