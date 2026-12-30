package com.mpeda.app.sevice;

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
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LogisticsService {

    private final LogisticsRepository logisticsRepository;
    private final LogisticLotStatusRepository logisticLotStatusRepository;
    private final ProcurementRepository procurementRepository;
    private final ProcurementLookupService procurementLookupService;
    private final SpeciesLookupService speciesLookupService;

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

        Map<String, LogisticsLotStatus> lotStatusById = new LinkedHashMap<>();
        if (request.getLots() != null) {
            for (LogisticsLotItem item : request.getLots()) {
                if (item == null || item.getLotId() == null || item.getLotId().isBlank()) {
                    continue;
                }
                String trimmedLotId = item.getLotId().trim();
                LogisticsLotStatus lotStatus = item.getStatus() != null
                        ? item.getStatus()
                        : LogisticsLotStatus.IN_TRANSIT;
                lotStatusById.putIfAbsent(trimmedLotId, lotStatus);
            }
        }
        if (lotStatusById.isEmpty()) {
            throw new BadRequestException("At least one valid lot ID is required");
        }

        if (targetStatus != TransportationStatus.CANCELED) {
            List<Logistics> activeAssignments = logisticsRepository.findActiveByLotIds(
                    String.join(",", lotStatusById.keySet()));
            if (activeAssignments != null && !activeAssignments.isEmpty()) {
                Set<String> conflictingLots = new LinkedHashSet<>();
                for (Logistics existing : activeAssignments) {
                    if (existing.getLots() == null) {
                        continue;
                    }
                    for (LogisticsLotItem item : existing.getLots()) {
                        if (item != null && item.getLotId() != null
                                && lotStatusById.containsKey(item.getLotId().trim())) {
                            conflictingLots.add(item.getLotId().trim());
                        }
                    }
                }
                if (!conflictingLots.isEmpty()) {
                    throw new ConflictException(
                            "Transportation is already assigned for lot(s): " + String.join(", ", conflictingLots));
                }
            }
        }

        List<LogisticsLotItem> normalizedLotStatuses = lotStatusById.entrySet().stream()
                .map(e -> new LogisticsLotItem(e.getKey(), e.getValue()))
                .toList();

        Logistics entity = new Logistics();
        entity.setExporterId(request.getExporterId());
        entity.setExporterName(request.getExporterName().trim());
        entity.setMobileNumber(request.getMobileNumber().trim());
        entity.setVehicleId(request.getVehicleId());
        entity.setRegistrationNumber(request.getRegistrationNumber().trim());
        entity.setVehicleDetails(request.getVehicleDetails().trim());
        entity.setPlantId(request.getPlantId());
        entity.setPlantAddress(request.getPlantAddress().trim());
        entity.setLots(new ArrayList<>(normalizedLotStatuses));
        entity.setAssignedAt(request.getDateTime() != null ? request.getDateTime() : OffsetDateTime.now(ZoneOffset.UTC));
        entity.setAgentId(request.getAgentId());
        entity.setStatus(targetStatus);
        entity.setRemarks(remarks);

        Logistics saved = logisticsRepository.save(entity);
        return toResponse(saved);
    }

    @Transactional
    public List<LogisticLotStatusResponse> createLotStatuses(CreateLogisticLotStatusRequest request) {
        Logistics logistics = logisticsRepository.findById(request.getLogisticId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Logistics record not found with id: " + request.getLogisticId()));

        Map<String, LogisticsLotItem> logisticsLotMap = new LinkedHashMap<>();
        if (logistics.getLots() != null) {
            for (LogisticsLotItem item : logistics.getLots()) {
                if (item != null && item.getLotId() != null && !item.getLotId().isBlank()) {
                    logisticsLotMap.putIfAbsent(item.getLotId().trim(), item);
                }
            }
        }

        Map<String, CreateLogisticLotStatusRequest.LotStatusEntry> requestedByLotId = new LinkedHashMap<>();
        if (request.getLots() != null) {
            for (CreateLogisticLotStatusRequest.LotStatusEntry entry : request.getLots()) {
                if (entry == null || entry.getLotId() == null || entry.getLotId().isBlank()) {
                    continue;
                }
                String trimmedLotId = entry.getLotId().trim();
                if (!logisticsLotMap.containsKey(trimmedLotId)) {
                    throw new BadRequestException(
                            "Lot ID " + trimmedLotId + " does not belong to logistics record " + logistics.getId());
                }
                LogisticsLotStatus targetStatus = entry.getStatus() != null
                        ? entry.getStatus()
                        : LogisticsLotStatus.EXPORTER_ACCEPTED;
                validateAcceptanceStatus(targetStatus);
                requestedByLotId.putIfAbsent(trimmedLotId, entry);
            }
        }

        if (requestedByLotId.isEmpty()) {
            throw new BadRequestException("At least one valid lot entry is required");
        }

        List<LogisticLotStatus> existing = logisticLotStatusRepository
                .findByLotIdIn(requestedByLotId.keySet());
        if (!existing.isEmpty()) {
            List<String> duplicateLots = existing.stream()
                    .map(LogisticLotStatus::getLotId)
                    .toList();
            throw new ConflictException(
                    "Lot status already exists for lot(s): " + String.join(", ", duplicateLots));
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        List<LogisticLotStatus> toSave = new ArrayList<>();
        for (Map.Entry<String, CreateLogisticLotStatusRequest.LotStatusEntry> mapEntry : requestedByLotId.entrySet()) {
            String lotId = mapEntry.getKey();
            CreateLogisticLotStatusRequest.LotStatusEntry entry = mapEntry.getValue();
            LogisticsLotStatus targetStatus = entry.getStatus() != null
                    ? entry.getStatus()
                    : LogisticsLotStatus.EXPORTER_ACCEPTED;

            OffsetDateTime acceptedAt = entry.getAcceptedAt() != null
                    ? entry.getAcceptedAt()
                    : (targetStatus == LogisticsLotStatus.EXPORTER_ACCEPTED ? now : null);
            OffsetDateTime approvedAt = entry.getApprovedAt() != null
                    ? entry.getApprovedAt()
                    : (targetStatus == LogisticsLotStatus.AGENT_ACCEPTED ? now : null);

            LogisticLotStatus row = new LogisticLotStatus();
            row.setLogisticId(logistics.getId());
            row.setExporterId(logistics.getExporterId());
            row.setAgentId(logistics.getAgentId());
            row.setLotId(lotId);
            row.setAcceptedQuantity(entry.getAcceptedQuantity());
            row.setAcceptedAt(acceptedAt);
            row.setApprovedAt(approvedAt);
            row.setStatus(targetStatus);
            toSave.add(row);

            LogisticsLotItem lotItem = logisticsLotMap.get(lotId);
            if (lotItem != null) {
                lotItem.setStatus(targetStatus);
            }
        }

        List<LogisticLotStatus> savedRows = logisticLotStatusRepository.saveAll(toSave);
        logistics.setLots(new ArrayList<>(logisticsLotMap.values()));
        logisticsRepository.save(logistics);

        return savedRows.stream()
                .map(LogisticsService::toLotStatusResponse)
                .toList();
    }

    @Transactional
    public LogisticLotStatusResponse updateLotStatus(String lotId, UpdateLogisticLotStatusRequest request) {
        if (lotId == null || lotId.isBlank()) {
            throw new BadRequestException("lotId is required");
        }
        String trimmedLotId = lotId.trim();
        LogisticLotStatus row = logisticLotStatusRepository.findByLotId(trimmedLotId)
                .orElseThrow(() -> new ResourceNotFoundException("Lot status record not found for lotId: " + trimmedLotId));

        LogisticsLotStatus targetStatus = request.getStatus();
        validateAcceptanceStatus(targetStatus);

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        row.setStatus(targetStatus);
        if (targetStatus == LogisticsLotStatus.AGENT_ACCEPTED) {
            row.setApprovedAt(request.getApprovedAt() != null ? request.getApprovedAt() : now);
        } else if (targetStatus == LogisticsLotStatus.EXPORTER_ACCEPTED) {
            if (request.getAcceptedAt() != null) {
                row.setAcceptedAt(request.getAcceptedAt());
            } else if (row.getAcceptedAt() == null) {
                row.setAcceptedAt(now);
            }
        }

        LogisticLotStatus saved = logisticLotStatusRepository.save(row);

        logisticsRepository.findById(row.getLogisticId()).ifPresent(logistics -> {
            if (logistics.getLots() != null) {
                boolean updated = false;
                for (LogisticsLotItem item : logistics.getLots()) {
                    if (item != null && row.getLotId().equals(item.getLotId())) {
                        item.setStatus(targetStatus);
                        updated = true;
                    }
                }
                if (updated) {
                    logistics.setLots(new ArrayList<>(logistics.getLots()));
                    logisticsRepository.save(logistics);
                }
            }
        });

        return toLotStatusResponse(saved);
    }

    private static void validateAcceptanceStatus(LogisticsLotStatus status) {
        if (status != LogisticsLotStatus.EXPORTER_ACCEPTED && status != LogisticsLotStatus.AGENT_ACCEPTED) {
            throw new BadRequestException(
                    "Invalid lot status " + status + "; allowed values are EXPORTER_ACCEPTED or AGENT_ACCEPTED");
        }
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

    @Transactional(readOnly = true)
    public List<LogisticsResponse> getLogisticsByExporter(UUID exporterId,
                                                          UUID agentId,
                                                          TransportationStatus status,
                                                          LocalDate date) {
        if (exporterId == null) {
            throw new BadRequestException("exporterId is required");
        }

        Specification<Logistics> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("exporterId"), exporterId));
            if (agentId != null) {
                predicates.add(cb.equal(root.get("agentId"), agentId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (date != null) {
                ZoneId istZone = ZoneId.of("Asia/Kolkata");
                OffsetDateTime startOfDay = date.atStartOfDay(istZone).toOffsetDateTime();
                OffsetDateTime endOfDay = date.plusDays(1).atStartOfDay(istZone).toOffsetDateTime();
                predicates.add(cb.greaterThanOrEqualTo(root.get("assignedAt"), startOfDay));
                predicates.add(cb.lessThan(root.get("assignedAt"), endOfDay));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        List<Logistics> records = logisticsRepository.findAll(
                spec,
                Sort.by(Sort.Direction.DESC, "assignedAt", "createdAt")
        );
        if (records.isEmpty()) {
            return List.of();
        }

        Set<UUID> agentIds = new LinkedHashSet<>();
        Set<String> allLotIds = new LinkedHashSet<>();
        for (Logistics record : records) {
            if (record.getAgentId() != null) {
                agentIds.add(record.getAgentId());
            }
            if (record.getLots() != null) {
                for (LogisticsLotItem item : record.getLots()) {
                    if (item != null && item.getLotId() != null && !item.getLotId().isBlank()) {
                        allLotIds.add(item.getLotId().trim());
                    }
                }
            }
        }

        Map<UUID, Map<String, Object>> agentsById = (procurementLookupService != null && !agentIds.isEmpty())
                ? procurementLookupService.findUsersByIds(agentIds)
                : Map.of();

        Map<String, UUID> speciesIdByLotId = new LinkedHashMap<>();
        Set<UUID> speciesIds = new LinkedHashSet<>();
        if (!allLotIds.isEmpty()) {
            for (Procurement p : procurementRepository.findByLotIdIn(allLotIds)) {
                if (p.getLotId() != null && p.getSpeciesId() != null) {
                    speciesIdByLotId.putIfAbsent(p.getLotId().trim(), p.getSpeciesId());
                    speciesIds.add(p.getSpeciesId());
                }
            }
        }

        Map<UUID, String> speciesNames = (!speciesIds.isEmpty() && speciesLookupService != null)
                ? speciesLookupService.findSpeciesNamesByIds(speciesIds)
                : Map.of();

        return records.stream().map(entity -> {
            List<LogisticsResponse.LotSpeciesDto> lotDetails = (entity.getLots() == null ? List.<LogisticsLotItem>of() : entity.getLots())
                    .stream()
                    .filter(Objects::nonNull)
                    .map(LogisticsLotItem::getLotId)
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(lotId -> {
                        UUID speciesId = speciesIdByLotId.get(lotId);
                        String speciesName = speciesId != null ? speciesNames.get(speciesId) : null;
                        return new LogisticsResponse.LotSpeciesDto(lotId, speciesId, speciesName);
                    })
                    .toList();

            Map<String, Object> agent = entity.getAgentId() != null
                    ? agentsById.getOrDefault(entity.getAgentId(), Map.of())
                    : Map.of();

            return toResponse(entity, agent, lotDetails);
        }).toList();
    }

    private static LogisticLotStatusResponse toLotStatusResponse(LogisticLotStatus entity) {
        return LogisticLotStatusResponse.builder()
                .id(entity.getId())
                .logisticId(entity.getLogisticId())
                .exporterId(entity.getExporterId())
                .agentId(entity.getAgentId())
                .lotId(entity.getLotId())
                .acceptedQuantity(entity.getAcceptedQuantity())
                .acceptedAt(entity.getAcceptedAt())
                .approvedAt(entity.getApprovedAt())
                .status(entity.getStatus())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private static LogisticsResponse toResponse(Logistics entity) {
        return toResponse(entity, null, null);
    }

    private static LogisticsResponse toResponse(Logistics entity,
                                              Map<String, Object> agent,
                                              List<LogisticsResponse.LotSpeciesDto> lotDetails) {
        return LogisticsResponse.builder()
                .logisticId(entity.getId())
                .exporterId(entity.getExporterId())
                .exporterName(entity.getExporterName())
                .mobileNumber(entity.getMobileNumber())
                .vehicleId(entity.getVehicleId())
                .registrationNumber(entity.getRegistrationNumber())
                .vehicleDetails(entity.getVehicleDetails())
                .plantId(entity.getPlantId())
                .plantAddress(entity.getPlantAddress())
                .lots(resolveResponseLots(entity))
                .dateTime(entity.getAssignedAt())
                .receivedAt(entity.getReceivedAt())
                .agentId(entity.getAgentId())
                .agent(agent)
                .lotDetails(lotDetails)
                .status(entity.getStatus())
                .remarks(entity.getRemarks())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private static List<LogisticsLotItem> resolveResponseLots(Logistics entity) {
        if (entity.getLots() == null || entity.getLots().isEmpty()) {
            return List.of();
        }
        return entity.getLots().stream()
                .filter(Objects::nonNull)
                .map(item -> new LogisticsLotItem(
                        item.getLotId(),
                        item.getStatus() != null ? item.getStatus() : LogisticsLotStatus.IN_TRANSIT
                ))
                .toList();
    }
}
