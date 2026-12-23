package com.mpeda.app.sevice;

import com.mpeda.app.dto.logistics.AssignTransportationRequest;
import com.mpeda.app.dto.logistics.LogisticsResponse;
import com.mpeda.app.entity.Logistics;
import com.mpeda.app.enums.TransportationStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.repository.LogisticsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LogisticsServiceTest {

    @Mock
    private LogisticsRepository logisticsRepository;

    @InjectMocks
    private LogisticsService logisticsService;

    @Test
    void assignTransportation_savesRecordWithDefaultAssignedStatus() {
        UUID id = UUID.randomUUID();
        OffsetDateTime assignedAt = OffsetDateTime.of(2026, 12, 23, 10, 30, 0, 0, ZoneOffset.UTC);

        when(logisticsRepository.save(any(Logistics.class))).thenAnswer(inv -> {
            Logistics l = inv.getArgument(0);
            l.setId(id);
            l.setCreatedAt(assignedAt);
            l.setUpdatedAt(assignedAt);
            return l;
        });

        AssignTransportationRequest request = AssignTransportationRequest.builder()
                .exporterId(UUID.randomUUID())
                .exporterName("Oceanic Marine Exports Pvt Ltd")
                .mobileNumber("9876543210")
                .vehicleId(UUID.randomUUID())
                .registrationNumber("KL-07-CD-4521")
                .vehicleDetails("Refrigerated Insulated Truck")
                .plantId(UUID.randomUUID())
                .plantAddress("Plot 12, Willingdon Island, Kochi")
                .lots(List.of("LOT-20261209-301DA56D", "LOT-20261209-0C4009BD"))
                .dateTime(assignedAt)
                .agentId(UUID.randomUUID())
                .build();

        LogisticsResponse response = logisticsService.assignTransportation(request);

        assertThat(response.getId()).isEqualTo(id);
        assertThat(response.getStatus()).isEqualTo(TransportationStatus.ASSIGNED);
        assertThat(response.getLots()).containsExactly("LOT-20261209-301DA56D", "LOT-20261209-0C4009BD");
        assertThat(response.getDateTime()).isEqualTo(assignedAt);
    }

    @Test
    void assignTransportation_throwsBadRequestWhenCanceledWithoutRemarks() {
        AssignTransportationRequest request = AssignTransportationRequest.builder()
                .exporterId(UUID.randomUUID())
                .exporterName("Oceanic Marine Exports Pvt Ltd")
                .mobileNumber("9876543210")
                .vehicleId(UUID.randomUUID())
                .registrationNumber("KL-07-CD-4521")
                .vehicleDetails("Refrigerated Insulated Truck")
                .plantId(UUID.randomUUID())
                .plantAddress("Plot 12, Willingdon Island, Kochi")
                .lots(List.of("LOT-20261209-301DA56D"))
                .agentId(UUID.randomUUID())
                .status(TransportationStatus.CANCELED)
                .remarks("   ")
                .build();

        assertThatThrownBy(() -> logisticsService.assignTransportation(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("remarks is required when status is CANCELED");
    }
}
