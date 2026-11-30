package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.HarbourRequest;
import com.mpeda.app.dto.response.HarbourResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.entity.HarbourEntity;
import com.mpeda.app.exception.ResourceAlreadyExistsException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.HarbourRepository;
import com.mpeda.app.service.HarbourService;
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
public class HarbourServiceImpl implements HarbourService {

    private final HarbourRepository harbourRepository;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<HarbourResponse> listHarbours(String search, String state, Boolean active, Pageable pageable) {
        log.debug("Listing harbours search='{}', state='{}', active={}", search, state, active);
        Specification<HarbourEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                Predicate codeMatch = cb.like(cb.lower(root.get("code")), pattern);
                Predicate nameMatch = cb.like(cb.lower(root.get("name")), pattern);
                predicates.add(cb.or(codeMatch, nameMatch));
            }
            if (StringUtils.hasText(state)) {
                predicates.add(cb.equal(cb.lower(root.get("state")), state.trim().toLowerCase()));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<HarbourEntity> page = harbourRepository.findAll(spec, pageable);
        return PagedResponse.fromPage(page.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public HarbourResponse createHarbour(HarbourRequest request) {
        log.info("Creating harbour code: {}", request.getCode());
        if (harbourRepository.existsByCode(request.getCode())) {
            throw new ResourceAlreadyExistsException("Harbour with code '" + request.getCode() + "' already exists.");
        }

        HarbourEntity entity = HarbourEntity.builder()
                .code(request.getCode().trim())
                .name(request.getName().trim())
                .state(request.getState())
                .country(StringUtils.hasText(request.getCountry()) ? request.getCountry().trim() : "INDIA")
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        HarbourEntity saved = harbourRepository.save(entity);
        log.info("Successfully created harbour ID: {}", saved.getId());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public HarbourResponse updateHarbour(UUID id, HarbourRequest request) {
        log.info("Updating harbour ID: {}", id);
        HarbourEntity entity = harbourRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Harbour not found with ID: " + id));

        if (harbourRepository.existsByCodeAndIdNot(request.getCode(), id)) {
            throw new ResourceAlreadyExistsException("Another harbour with code '" + request.getCode() + "' already exists.");
        }

        entity.setCode(request.getCode().trim());
        entity.setName(request.getName().trim());
        entity.setState(request.getState());
        if (StringUtils.hasText(request.getCountry())) {
            entity.setCountry(request.getCountry().trim());
        }
        entity.setLatitude(request.getLatitude());
        entity.setLongitude(request.getLongitude());
        if (request.getActive() != null) {
            entity.setActive(request.getActive());
        }

        HarbourEntity updated = harbourRepository.save(entity);
        log.info("Successfully updated harbour ID: {}", updated.getId());
        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public HarbourResponse getHarbourById(UUID id) {
        HarbourEntity entity = harbourRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Harbour not found with ID: " + id));
        return mapToResponse(entity);
    }

    private HarbourResponse mapToResponse(HarbourEntity entity) {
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
}
