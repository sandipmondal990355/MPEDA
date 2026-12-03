package com.mpeda.app.service.impl;

import com.mpeda.app.client.CatchClient;
import com.mpeda.app.client.DocumentClient;
import com.mpeda.app.client.VesselTripClient;
import com.mpeda.app.dto.client.ExternalTripDto;
import com.mpeda.app.dto.request.VesselRequest;
import com.mpeda.app.dto.request.VesselUpdateRequest;
import com.mpeda.app.dto.response.FishingGearResponse;
import com.mpeda.app.dto.response.HarbourResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.VesselResponse;
import com.mpeda.app.dto.response.OwnerVesselSummaryResponse;
import com.mpeda.app.dto.response.OwnerVesselsResponse;
import com.mpeda.app.dto.response.VesselDocumentDto;
import com.mpeda.app.dto.response.VesselTripCatchSummaryResponse;
import com.mpeda.app.dto.response.VesselTripSummaryDto;
import com.mpeda.app.entity.FishingGearEntity;
import com.mpeda.app.entity.HarbourEntity;
import com.mpeda.app.entity.VesselEntity;
import com.mpeda.app.entity.enums.VesselStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ResourceAlreadyExistsException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.FishingGearRepository;
import com.mpeda.app.repository.HarbourRepository;
import com.mpeda.app.repository.VesselRepository;
import com.mpeda.app.service.VesselService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class VesselServiceImpl implements VesselService {

    private final VesselRepository vesselRepository;
    private final HarbourRepository harbourRepository;
    private final FishingGearRepository fishingGearRepository;
    private final VesselTripClient vesselTripClient;
    private final CatchClient catchClient;
    private final DocumentClient documentClient;

    private static final String TRIP_STATUS_ACTIVE = "ACTIVE";
    private static final String TRIP_STATUS_ARRIVED = "ARRIVED";

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<VesselResponse> searchVessels(String registrationNo, String name, UUID ownerId, VesselStatus status, Pageable pageable) {
        log.debug("Searching vessels registrationNo='{}', name='{}', ownerId={}, status={}", registrationNo, name, ownerId, status);
        Specification<VesselEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(registrationNo)) {
                predicates.add(cb.like(cb.lower(root.get("registrationNo")), "%" + registrationNo.trim().toLowerCase() + "%"));
            }
            if (StringUtils.hasText(name)) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + name.trim().toLowerCase() + "%"));
            }
            if (ownerId != null) {
                predicates.add(cb.equal(root.get("ownerId"), ownerId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<VesselEntity> page = vesselRepository.findAll(spec, pageable);
        List<VesselResponse> content = mapToResponses(page.getContent());
        return PagedResponse.<VesselResponse>builder()
                .content(content)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .isLast(page.isLast())
                .build();
    }

    @Override
    @Transactional
    public VesselResponse createVessel(VesselRequest request) {
        log.info("Creating vessel regNo: {}", request.getRegistrationNo());
        if (vesselRepository.existsByRegistrationNo(request.getRegistrationNo())) {
            throw new ResourceAlreadyExistsException("Vessel with registration number '" + request.getRegistrationNo() + "' already exists.");
        }
        if (StringUtils.hasText(request.getLicenseNo()) && vesselRepository.existsByLicenseNo(request.getLicenseNo().trim())) {
            throw new ResourceAlreadyExistsException("Vessel with license number '" + request.getLicenseNo().trim() + "' already exists.");
        }

        VesselEntity entity = VesselEntity.builder()
                .registrationNo(request.getRegistrationNo().trim())
                .name(request.getName().trim())
                .imoNo(StringUtils.hasText(request.getImoNo()) ? request.getImoNo().trim() : null)
                .ownerId(request.getOwnerId())
                .flagCountry(StringUtils.hasText(request.getFlagCountry()) ? request.getFlagCountry().trim() : "INDIA")
                .licenseNo(StringUtils.hasText(request.getLicenseNo()) ? request.getLicenseNo().trim() : null)
                .size(StringUtils.hasText(request.getSize()) ? request.getSize().trim() : null)
                .status(request.getStatus() != null ? request.getStatus() : VesselStatus.ACTIVE)
                .callSign(trimToNull(request.getCallSign()))
                .address(trimToNull(request.getAddress()))
                .fishingGear(distinctIds(request.getFishingGear()))
//                .fishingGear(trimToNull(request.getFishingGear()))
                .homePort(request.getHomePort())
                .build();

        VesselEntity saved = vesselRepository.save(entity);
        log.info("Successfully created vessel ID: {}", saved.getId());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public VesselResponse updateVessel(UUID id, VesselUpdateRequest request) {
        log.info("Updating vessel ID: {}", id);
        VesselEntity entity = vesselRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vessel not found with ID: " + id));

        if (StringUtils.hasText(request.getRegistrationNo())
                && vesselRepository.existsByRegistrationNoAndIdNot(request.getRegistrationNo().trim(), id)) {
            throw new ResourceAlreadyExistsException("Another vessel with registration number '" + request.getRegistrationNo().trim() + "' already exists.");
        }
        if (StringUtils.hasText(request.getImoNo()) && vesselRepository.existsByImoNoAndIdNot(request.getImoNo().trim(), id)) {
            throw new ResourceAlreadyExistsException("Another vessel with IMO number '" + request.getImoNo().trim() + "' already exists.");
        }
        if (StringUtils.hasText(request.getLicenseNo()) && vesselRepository.existsByLicenseNoAndIdNot(request.getLicenseNo().trim(), id)) {
            throw new ResourceAlreadyExistsException("Another vessel with license number '" + request.getLicenseNo().trim() + "' already exists.");
        }

        entity.setRegistrationNo(request.getRegistrationNo().trim());
        entity.setName(request.getName().trim());
        entity.setImoNo(StringUtils.hasText(request.getImoNo()) ? request.getImoNo().trim() : null);
        entity.setOwnerId(request.getOwnerId());
        entity.setFlagCountry(StringUtils.hasText(request.getFlagCountry()) ? request.getFlagCountry().trim() : "INDIA");
        entity.setLicenseNo(StringUtils.hasText(request.getLicenseNo()) ? request.getLicenseNo().trim() : null);
        entity.setSize(StringUtils.hasText(request.getSize()) ? request.getSize().trim() : null);
        entity.setCallSign(trimToNull(request.getCallSign()));
        entity.setAddress(trimToNull(request.getAddress()));
        if (request.getFishingGear() != null) {
            entity.setFishingGear(distinctIds(request.getFishingGear()));
        }
//        entity.setFishingGear(trimToNull(request.getFishingGear()));
        entity.setHomePort(request.getHomePort());
        if (request.getStatus() != null) {
            entity.setStatus(request.getStatus());
        }

        VesselEntity updated = vesselRepository.save(entity);
        log.info("Successfully updated vessel ID: {}", updated.getId());
        return mapToResponse(updated);
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    @Override
    @Transactional(readOnly = true)
    public VesselResponse getVesselById(UUID id) {
        VesselEntity entity = vesselRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vessel not found with ID: " + id));
        return mapToResponse(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public VesselTripCatchSummaryResponse getVesselTripCatchSummary(UUID vesselId, UUID tripId) {
        log.info("Generating trip & catch summary for vesselId: {}, tripId filter: {}", vesselId, tripId);
        VesselEntity vessel = vesselRepository.findById(vesselId)
                .orElseThrow(() -> new ResourceNotFoundException("Vessel not found with ID: " + vesselId));

        // Step 1: Vessel ID -> Trips
        List<ExternalTripDto> allTrips = vesselTripClient.getTripsByVesselId(vesselId);
        long totalTripsCount = allTrips.size();

        List<ExternalTripDto> targetTrips = allTrips;
        if (tripId != null) {
            targetTrips = allTrips.stream()
                    .filter(t -> tripId.equals(t.getId()))
                    .toList();
            if (targetTrips.isEmpty()) {
                throw new BadRequestException("Trip with ID " + tripId + " does not belong to vessel " + vesselId);
            }
        }

        return buildVesselSummary(vessel, totalTripsCount, targetTrips);
    }

    @Override
    @Transactional(readOnly = true)
    public OwnerVesselsResponse getVesselsWithoutActiveTripByOwner(UUID ownerId, Pageable pageable) {
        log.info("Fetching vessels without ACTIVE trip for ownerId: {}, page={}, size={}",
                ownerId, pageable.getPageNumber(), pageable.getPageSize());

        // Step 1: owner -> vessels (sorted as requested; pagination is applied after the trip check)
        List<VesselEntity> ownerVessels = vesselRepository.findByOwnerId(ownerId, pageable.getSort());

        // Step 2: vessel -> trips. Any vessel with an ACTIVE trip is dropped.
        List<VesselEntity> eligible = ownerVessels.stream()
                .filter(v -> {
                    boolean hasActive = vesselTripClient.existsTripByVesselIdAndStatus(v.getId(), TRIP_STATUS_ACTIVE);
                    if (hasActive) {
                        log.debug("Skipping vessel {} - it has an ACTIVE trip", v.getId());
                    }
                    return !hasActive;
                })
                .toList();

        // Step 3: paginate the eligible vessels; only a trip count per vessel (no trip list)
        int from = (int) Math.min(pageable.getOffset(), eligible.size());
        int to = Math.min(from + pageable.getPageSize(), eligible.size());
        List<OwnerVesselSummaryResponse> content = eligible.subList(from, to).stream()
                .map(v -> OwnerVesselSummaryResponse.builder()
                        .vesselId(v.getId())
                        .registrationNo(v.getRegistrationNo())
                        .name(v.getName())
                        .imoNo(v.getImoNo())
                        .flagCountry(v.getFlagCountry())
                        .licenseNo(v.getLicenseNo())
                        .size(v.getSize())
                        .status(v.getStatus())
                        .totalTrips(vesselTripClient.countTripsByVesselId(v.getId()))
                        .build())
                .toList();

        int pageSize = pageable.getPageSize();
        PagedResponse<OwnerVesselSummaryResponse> vessels = PagedResponse.<OwnerVesselSummaryResponse>builder()
                .content(content)
                .pageNumber(pageable.getPageNumber())
                .pageSize(pageSize)
                .totalElements(eligible.size())
                .totalPages((int) Math.ceil((double) eligible.size() / pageSize))
                .isLast(to >= eligible.size())
                .build();

        // Step 4: owner's signature document. It is stored with resourceId = vesselId, so check the owner's
        // eligible vessels in order and take the first OWNER_SIGNATURE found (the captain's token is forwarded).
        VesselDocumentDto document = null;
        for (VesselEntity v : eligible) {
            document = documentClient.getOwnerSignatureDocument(v.getId()).orElse(null);
            if (document != null) {
                break;
            }
        }

        return OwnerVesselsResponse.builder()
                .signatureDocument(document)
                .vessels(vessels)
                .build();
    }

    /** Builds the vessel summary (trips list with catch counts, plus certificate count). */
    private VesselTripCatchSummaryResponse buildVesselSummary(VesselEntity vessel, long totalTripsCount, List<ExternalTripDto> targetTrips) {
        UUID vesselId = vessel.getId();
        // Step 2: Trip ID -> Catch Records (count per trip and aggregated total count)
        long totalCatchRecords = 0L;
        List<VesselTripSummaryDto> tripSummaryList = new ArrayList<>();

        for (ExternalTripDto trip : targetTrips) {
            long tripCatchCount = 0L;
            if (trip.getId() != null) {
                tripCatchCount = catchClient.getCatchRecordCountByTripId(trip.getId());
            }
            totalCatchRecords += tripCatchCount;

            tripSummaryList.add(VesselTripSummaryDto.builder()
                    .tripId(trip.getId())
                    .tripNo(trip.getTripNo())
                    .status(trip.getStatus())
                    .fishingAreaCode(trip.getFishingAreaCode())
                    .departureAt(trip.getDepartureAt())
                    .arrivalAt(trip.getArrivalAt())
                    .expectedReturnAt(trip.getExpectedReturnAt())
                    .catchRecordCount(tripCatchCount)
                    .build());
        }

        // Step 3: Fetch certificates count if document service is available
        Long certificatesCount = documentClient.getCertificateCountByVesselId(vesselId);

        return VesselTripCatchSummaryResponse.builder()
                .vesselId(vessel.getId())
                .registrationNo(vessel.getRegistrationNo())
                .name(vessel.getName())
                .imoNo(vessel.getImoNo())
                .flagCountry(vessel.getFlagCountry())
                .licenseNo(vessel.getLicenseNo())
                .size(vessel.getSize())
                .status(vessel.getStatus())
                .totalTrips(totalTripsCount)
                .totalCatchRecords(totalCatchRecords)
                .totalCertificates(certificatesCount)
                .trips(tripSummaryList)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public VesselTripSummaryDto getTripCatchSummary(UUID vesselId, UUID tripId) {
        log.info("Generating catch summary for vesselId: {}, specific tripId: {}", vesselId, tripId);
        if (!vesselRepository.existsById(vesselId)) {
            throw new ResourceNotFoundException("Vessel not found with ID: " + vesselId);
        }

        ExternalTripDto trip = vesselTripClient.getTripById(tripId);
        if (trip.getVesselId() == null || !trip.getVesselId().equals(vesselId)) {
            throw new BadRequestException("Trip with ID " + tripId + " does not belong to vessel " + vesselId);
        }

        long catchCount = catchClient.getCatchRecordCountByTripId(tripId);

        return VesselTripSummaryDto.builder()
                .tripId(trip.getId())
                .tripNo(trip.getTripNo())
                .status(trip.getStatus())
                .fishingAreaCode(trip.getFishingAreaCode())
                .departureAt(trip.getDepartureAt())
                .arrivalAt(trip.getArrivalAt())
                .expectedReturnAt(trip.getExpectedReturnAt())
                .catchRecordCount(catchCount)
                .build();
    }

    private List<UUID> distinctIds(List<UUID> ids) {
        if (ids == null) {
            return new ArrayList<>();
        }
        return ids.stream().filter(Objects::nonNull).distinct().collect(Collectors.toCollection(ArrayList::new));
    }

    private VesselResponse mapToResponse(VesselEntity entity) {
        return mapToResponses(List.of(entity)).get(0);
    }

    private List<VesselResponse> mapToResponses(List<VesselEntity> entities) {
        if (entities == null || entities.isEmpty()) {
            return List.of();
        }

        Set<UUID> homePortIds = entities.stream()
                .map(VesselEntity::getHomePort)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<UUID, HarbourResponse> harbourMap = homePortIds.isEmpty()
                ? Collections.emptyMap()
                : harbourRepository.findAllById(homePortIds).stream()
                        .collect(Collectors.toMap(HarbourEntity::getId, this::toHarbourResponse, (a, b) -> a));

        Set<UUID> gearIds = entities.stream()
                .map(VesselEntity::getFishingGear)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<UUID, FishingGearResponse> gearMap = gearIds.isEmpty()
                ? Collections.emptyMap()
                : fishingGearRepository.findAllById(gearIds).stream()
                        .collect(Collectors.toMap(FishingGearEntity::getId, this::toFishingGearResponse, (a, b) -> a));

        return entities.stream()
                .map(entity -> {
                    HarbourResponse resolvedHomePort = entity.getHomePort() == null
                            ? null
                            : harbourMap.get(entity.getHomePort());

                    List<FishingGearResponse> resolvedGears = entity.getFishingGear() == null
                            ? List.of()
                            : entity.getFishingGear().stream()
                                    .filter(Objects::nonNull)
                                    .map(gearMap::get)
                                    .filter(Objects::nonNull)
                                    .toList();

                    return VesselResponse.builder()
                            .id(entity.getId())
                            .registrationNo(entity.getRegistrationNo())
                            .name(entity.getName())
                            .imoNo(entity.getImoNo())
                            .ownerId(entity.getOwnerId())
                            .flagCountry(entity.getFlagCountry())
                            .licenseNo(entity.getLicenseNo())
                            .size(entity.getSize())
                            .callSign(entity.getCallSign())
                            .address(entity.getAddress())
                            .fishingGear(resolvedGears)
                            .homePort(resolvedHomePort)
                            .status(entity.getStatus())
                            .createdAt(entity.getCreatedAt())
                            .updatedAt(entity.getUpdatedAt())
                            .build();
                })
                .toList();
    }

    private HarbourResponse toHarbourResponse(HarbourEntity entity) {
        return HarbourResponse.builder()
                .id(entity.getId())
                .code(entity.getCode())
                .name(entity.getName())
                .state(entity.getState())
                .country(entity.getCountry())
                .latitude(entity.getLatitude())
                .longitude(entity.getLongitude())
                .active(entity.getActive())
                .build();
    }

    private FishingGearResponse toFishingGearResponse(FishingGearEntity entity) {
        return FishingGearResponse.builder()
                .id(entity.getId())
                .code(entity.getCode())
                .name(entity.getName())
                .description(entity.getDescription())
                .active(entity.getActive())
                .build();
    }
}
