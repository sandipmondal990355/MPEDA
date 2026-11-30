package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.FishingGearRequest;
import com.mpeda.app.dto.response.FishingGearResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.entity.FishingGearEntity;
import com.mpeda.app.exception.ResourceAlreadyExistsException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.FishingGearRepository;
import com.mpeda.app.service.FishingGearService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FishingGearServiceImpl implements FishingGearService {

    private final FishingGearRepository gearRepository;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<FishingGearResponse> listGears(Boolean active, Pageable pageable) {
        log.debug("Listing fishing gears with active={}, page={}", active, pageable.getPageNumber());
        Specification<FishingGearEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<FishingGearEntity> page = gearRepository.findAll(spec, pageable);
        return PagedResponse.fromPage(page.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public FishingGearResponse createGear(FishingGearRequest request) {
        log.info("Creating fishing gear code: {}", request.getCode());
        if (gearRepository.existsByCode(request.getCode())) {
            throw new ResourceAlreadyExistsException("Fishing gear with code '" + request.getCode() + "' already exists.");
        }

        FishingGearEntity entity = FishingGearEntity.builder()
                .code(request.getCode().trim())
                .name(request.getName().trim())
                .description(request.getDescription())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        FishingGearEntity saved = gearRepository.save(entity);
        log.info("Successfully created gear ID: {}", saved.getId());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public FishingGearResponse updateGear(UUID id, FishingGearRequest request) {
        log.info("Updating fishing gear ID: {}", id);
        FishingGearEntity entity = gearRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fishing gear not found with ID: " + id));

        if (gearRepository.existsByCodeAndIdNot(request.getCode(), id)) {
            throw new ResourceAlreadyExistsException("Another fishing gear with code '" + request.getCode() + "' already exists.");
        }

        entity.setCode(request.getCode().trim());
        entity.setName(request.getName().trim());
        entity.setDescription(request.getDescription());
        if (request.getActive() != null) {
            entity.setActive(request.getActive());
        }

        FishingGearEntity updated = gearRepository.save(entity);
        log.info("Successfully updated gear ID: {}", updated.getId());
        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public FishingGearResponse getGearById(UUID id) {
        FishingGearEntity entity = gearRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fishing gear not found with ID: " + id));
        return mapToResponse(entity);
    }

    private FishingGearResponse mapToResponse(FishingGearEntity entity) {
        return FishingGearResponse.builder()
                .id(entity.getId())
                .code(entity.getCode())
                .name(entity.getName())
                .description(entity.getDescription())
                .active(entity.getActive())
                .build();
    }
}
