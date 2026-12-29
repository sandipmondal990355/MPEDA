package com.mpeda.app.sevice;

import com.mpeda.app.dto.logistics.AssignTransportationRequest;
import com.mpeda.app.dto.logistics.LogisticsResponse;
import com.mpeda.app.entity.Logistics;
import com.mpeda.app.enums.TransportationStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.LogisticsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LogisticsService {

    private final LogisticsRepository logisticsRepository;

    @Transactional
    public LogisticsResponse assignTransportation(AssignTransportationRequest request) {
        TransportationStatus targetStatus = request.getStatus() != null
                ? request.getStatus()
                : TransportationStatus.ASSIGNED;

        String remarks = request.getRemarks() != null && !request.getRemarks().isBlank()
                ? request.getRemarks().trim()
                : null;

        if (targetStatus == TransportationStatus.CANCELED && remarks == null) {
            throw new BadRequestException("remarks is required when status is CANCELED");
        }

        List<String> normalizedLots = request.getLots() == null
                ? List.of()
                : request.getLots().stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
        if (normalizedLots.isEmpty()) {
            throw new BadRequestException("At least one valid lot ID is required");
        }

        Logistics entity = new Logistics();
        entity.setExporterId(request.getExporterId());
        entity.setExporterName(request.getExporterName().trim());
        entity.setMobileNumber(request.getMobileNumber().trim());
        entity.setVehicleId(request.getVehicleId());
        entity.setRegistrationNumber(request.getRegistrationNumber().trim());
        entity.setVehicleDetails(request.getVehicleDetails().trim());
        entity.setPlantId(request.getPlantId());
        entity.setPlantAddress(request.getPlantAddress().trim());
        entity.setLots(new ArrayList<>(normalizedLots));
        entity.setAssignedAt(request.getDateTime() != null ? request.getDateTime() : OffsetDateTime.now(ZoneOffset.UTC));
        entity.setAgentId(request.getAgentId());
        entity.setStatus(targetStatus);
        entity.setRemarks(remarks);

        Logistics saved = logisticsRepository.save(entity);
        return toResponse(saved);
    }

    @Transactional
    public LogisticsResponse markAsReceived(UUID logisticsId) {
        if (logisticsId == null) {
            throw new BadRequestException("logisticsId is required");
        }
        Logistics entity = logisticsRepository.findById(logisticsId)
                .orElseThrow(() -> new ResourceNotFoundException("Logistics record not found with id: " + logisticsId));

        if (entity.getStatus() != TransportationStatus.ASSIGNED) {
            throw new BadRequestException(
                    "Only ASSIGNED logistics records can be marked as RECEIVED. Current status: " + entity.getStatus());
        }

        entity.setStatus(TransportationStatus.RECEIVED);
        entity.setReceivedAt(OffsetDateTime.now(ZoneOffset.UTC));

        Logistics saved = logisticsRepository.save(entity);
        return toResponse(saved);
    }

    private static LogisticsResponse toResponse(Logistics entity) {
        return LogisticsResponse.builder()
                .id(entity.getId())
                .exporterId(entity.getExporterId())
                .exporterName(entity.getExporterName())
                .mobileNumber(entity.getMobileNumber())
                .vehicleId(entity.getVehicleId())
                .registrationNumber(entity.getRegistrationNumber())
                .vehicleDetails(entity.getVehicleDetails())
                .plantId(entity.getPlantId())
                .plantAddress(entity.getPlantAddress())
                .lots(entity.getLots() == null ? List.of() : new ArrayList<>(entity.getLots()))
                .dateTime(entity.getAssignedAt())
                .receivedAt(entity.getReceivedAt())
                .agentId(entity.getAgentId())
                .status(entity.getStatus())
                .remarks(entity.getRemarks())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
