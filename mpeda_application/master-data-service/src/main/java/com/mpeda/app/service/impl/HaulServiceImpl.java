package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.HaulRequest;
import com.mpeda.app.dto.response.HaulResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.entity.FishingGearEntity;
import com.mpeda.app.entity.HaulEntity;
import com.mpeda.app.entity.enums.HaulStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.FishingGearRepository;
import com.mpeda.app.repository.HaulRepository;
import com.mpeda.app.service.HaulService;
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
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class HaulServiceImpl implements HaulService {

    private final HaulRepository haulRepository;
    private final FishingGearRepository gearRepository;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<HaulResponse> listHauls(String search, UUID tripId, UUID gearId, String areaCode, HaulStatus status, Pageable pageable) {
        log.debug("Listing hauls search='{}', tripId={}, gearId={}, areaCode={}, status={}", search, tripId, gearId, areaCode, status);
        Specification<HaulEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("haulNo")), pattern),
                        cb.like(cb.lower(root.get("name")), pattern)));
            }
            if (tripId != null) {
                predicates.add(cb.equal(root.get("tripId"), tripId));
            }
            if (gearId != null) {
                predicates.add(cb.equal(root.get("gear").get("id"), gearId));
            }
            if (StringUtils.hasText(areaCode)) {
                predicates.add(cb.equal(cb.lower(root.get("areaCode")), areaCode.trim().toLowerCase()));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<HaulEntity> page = haulRepository.findAll(spec, pageable);
        return PagedResponse.fromPage(page.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public HaulResponse createHaul(HaulRequest request) {
        log.info("Creating haul no: {}", request.getHaulNo());
        validateTimes(request);

        HaulEntity entity = HaulEntity.builder()
                .name(request.getName().trim())
                .tripId(request.getTripId())
                .haulNo(request.getHaulNo().trim())
                .gear(resolveGear(request.getGearId()))
                .startedAt(request.getStartedAt())
                .endedAt(request.getEndedAt())
                .areaCode(trimToNull(request.getAreaCode()))
                .status(request.getStatus() != null ? request.getStatus() : HaulStatus.OPEN)
                .build();

        HaulEntity saved = haulRepository.save(entity);
        log.info("Successfully created haul ID: {}", saved.getId());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public HaulResponse updateHaul(UUID id, HaulRequest request) {
        log.info("Updating haul ID: {}", id);
        HaulEntity entity = haulRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Haul not found with ID: " + id));
        validateTimes(request);

        entity.setName(request.getName().trim());
        entity.setTripId(request.getTripId());
        entity.setHaulNo(request.getHaulNo().trim());
        entity.setGear(resolveGear(request.getGearId()));
        entity.setStartedAt(request.getStartedAt());
        entity.setEndedAt(request.getEndedAt());
        entity.setAreaCode(trimToNull(request.getAreaCode()));
        if (request.getStatus() != null) {
            entity.setStatus(request.getStatus());
        }

        HaulEntity updated = haulRepository.save(entity);
        log.info("Successfully updated haul ID: {}", updated.getId());
        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public HaulResponse getHaulById(UUID id) {
        HaulEntity entity = haulRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Haul not found with ID: " + id));
        return mapToResponse(entity);
    }

    private FishingGearEntity resolveGear(UUID gearId) {
        if (gearId == null) {
            return null;
        }
        return gearRepository.findById(gearId)
                .orElseThrow(() -> new ResourceNotFoundException("Fishing gear not found with ID: " + gearId));
    }

    private void validateTimes(HaulRequest request) {
        if (request.getStartedAt() != null && request.getEndedAt() != null
                && request.getEndedAt().isBefore(request.getStartedAt())) {
            throw new BadRequestException("Haul end time must not be before start time.");
        }
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private HaulResponse mapToResponse(HaulEntity entity) {
        return HaulResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .tripId(entity.getTripId())
                .haulNo(entity.getHaulNo())
                .gearId(entity.getGear() != null ? entity.getGear().getId() : null)
                .gearName(entity.getGear() != null ? entity.getGear().getName() : null)
                .startedAt(entity.getStartedAt())
                .endedAt(entity.getEndedAt())
                .areaCode(entity.getAreaCode())
                .status(entity.getStatus())
                .build();
    }
}
