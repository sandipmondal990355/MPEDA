package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.LandingCentreRequest;
import com.mpeda.app.dto.response.LandingCentreResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.entity.HarbourEntity;
import com.mpeda.app.entity.LandingCentreEntity;
import com.mpeda.app.exception.ResourceAlreadyExistsException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.HarbourRepository;
import com.mpeda.app.repository.LandingCentreRepository;
import com.mpeda.app.service.LandingCentreService;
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
public class LandingCentreServiceImpl implements LandingCentreService {

    private final LandingCentreRepository landingCentreRepository;
    private final HarbourRepository harbourRepository;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<LandingCentreResponse> listLandingCentres(UUID harbourId, String search, Boolean active, Pageable pageable) {
        log.debug("Listing landing centres harbourId={}, search='{}', active={}", harbourId, search, active);
        Specification<LandingCentreEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (harbourId != null) {
                predicates.add(cb.equal(root.get("harbour").get("id"), harbourId));
            }
            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                Predicate codeMatch = cb.like(cb.lower(root.get("code")), pattern);
                Predicate nameMatch = cb.like(cb.lower(root.get("name")), pattern);
                predicates.add(cb.or(codeMatch, nameMatch));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<LandingCentreEntity> page = landingCentreRepository.findAll(spec, pageable);
        return PagedResponse.fromPage(page.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public LandingCentreResponse createLandingCentre(LandingCentreRequest request) {
        log.info("Creating landing centre code: {} for harbourId: {}", request.getCode(), request.getHarbourId());
        HarbourEntity harbour = harbourRepository.findById(request.getHarbourId())
                .orElseThrow(() -> new ResourceNotFoundException("Harbour not found with ID: " + request.getHarbourId()));

        if (landingCentreRepository.existsByCode(request.getCode())) {
            throw new ResourceAlreadyExistsException("Landing centre with code '" + request.getCode() + "' already exists.");
        }

        LandingCentreEntity entity = LandingCentreEntity.builder()
                .harbour(harbour)
                .code(request.getCode().trim())
                .name(request.getName().trim())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        LandingCentreEntity saved = landingCentreRepository.save(entity);
        log.info("Successfully created landing centre ID: {}", saved.getId());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public LandingCentreResponse updateLandingCentre(UUID id, LandingCentreRequest request) {
        log.info("Updating landing centre ID: {}", id);
        LandingCentreEntity entity = landingCentreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Landing centre not found with ID: " + id));

        HarbourEntity harbour = harbourRepository.findById(request.getHarbourId())
                .orElseThrow(() -> new ResourceNotFoundException("Harbour not found with ID: " + request.getHarbourId()));

        if (landingCentreRepository.existsByCodeAndIdNot(request.getCode(), id)) {
            throw new ResourceAlreadyExistsException("Another landing centre with code '" + request.getCode() + "' already exists.");
        }

        entity.setHarbour(harbour);
        entity.setCode(request.getCode().trim());
        entity.setName(request.getName().trim());
        entity.setLatitude(request.getLatitude());
        entity.setLongitude(request.getLongitude());
        if (request.getActive() != null) {
            entity.setActive(request.getActive());
        }

        LandingCentreEntity updated = landingCentreRepository.save(entity);
        log.info("Successfully updated landing centre ID: {}", updated.getId());
        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public LandingCentreResponse getLandingCentreById(UUID id) {
        LandingCentreEntity entity = landingCentreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Landing centre not found with ID: " + id));
        return mapToResponse(entity);
    }

    private LandingCentreResponse mapToResponse(LandingCentreEntity entity) {
        return LandingCentreResponse.builder()
                .id(entity.getId())
                .harbourId(entity.getHarbour() != null ? entity.getHarbour().getId() : null)
                .harbourName(entity.getHarbour() != null ? entity.getHarbour().getName() : null)
                .code(entity.getCode())
                .name(entity.getName())
                .latitude(entity.getLatitude())
                .longitude(entity.getLongitude())
                .active(entity.getActive())
                .build();
    }
}
