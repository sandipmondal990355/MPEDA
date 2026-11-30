package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.SpeciesRequest;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.SpeciesResponse;
import com.mpeda.app.entity.SpeciesEntity;
import com.mpeda.app.exception.ResourceAlreadyExistsException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.SpeciesRepository;
import com.mpeda.app.service.SpeciesService;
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
public class SpeciesServiceImpl implements SpeciesService {

    private final SpeciesRepository speciesRepository;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<SpeciesResponse> searchSpecies(String search, Boolean active, Pageable pageable) {
        log.debug("Searching species with search='{}', active={}, page={}", search, active, pageable.getPageNumber());
        Specification<SpeciesEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                Predicate faocodeMatch = cb.like(cb.lower(root.get("faocode")), pattern);
                Predicate commonNameMatch = cb.like(cb.lower(root.get("commonName")), pattern);
                Predicate scientificNameMatch = cb.like(cb.lower(root.get("scientificName")), pattern);
                predicates.add(cb.or(faocodeMatch, commonNameMatch, scientificNameMatch));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<SpeciesEntity> page = speciesRepository.findAll(spec, pageable);
        Page<SpeciesResponse> responsePage = page.map(this::mapToResponse);
        return PagedResponse.fromPage(responsePage);
    }

    @Override
    @Transactional
    public SpeciesResponse createSpecies(SpeciesRequest request) {
        log.info("Creating new species with FAO Code: {}", request.getFaocode());
        if (speciesRepository.existsByFaocode(request.getFaocode())) {
            throw new ResourceAlreadyExistsException("Species with FAO Code '" + request.getFaocode() + "' already exists.");
        }

        SpeciesEntity entity = SpeciesEntity.builder()
                .faocode(request.getFaocode().trim())
                .commonName(request.getCommonName().trim())
                .scientificName(request.getScientificName().trim())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        SpeciesEntity saved = speciesRepository.save(entity);
        log.info("Successfully created species ID: {}", saved.getId());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public SpeciesResponse updateSpecies(UUID id, SpeciesRequest request) {
        log.info("Updating species ID: {}", id);
        SpeciesEntity entity = speciesRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Species not found with ID: " + id));

        if (speciesRepository.existsByFaocodeAndIdNot(request.getFaocode(), id)) {
            throw new ResourceAlreadyExistsException("Another species with FAO Code '" + request.getFaocode() + "' already exists.");
        }

        entity.setFaocode(request.getFaocode().trim());
        entity.setCommonName(request.getCommonName().trim());
        entity.setScientificName(request.getScientificName().trim());
        if (request.getActive() != null) {
            entity.setActive(request.getActive());
        }

        SpeciesEntity updated = speciesRepository.save(entity);
        log.info("Successfully updated species ID: {}", updated.getId());
        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public SpeciesResponse getSpeciesById(UUID id) {
        log.debug("Fetching species by ID: {}", id);
        SpeciesEntity entity = speciesRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Species not found with ID: " + id));
        return mapToResponse(entity);
    }

    @Override
    @Transactional
    public void deleteSpecies(UUID id) {
        log.info("Deleting species ID: {}", id);
        if (!speciesRepository.existsById(id)) {
            throw new ResourceNotFoundException("Species not found with ID: " + id);
        }
        speciesRepository.deleteById(id);
        log.info("Successfully deleted species ID: {}", id);
    }

    private SpeciesResponse mapToResponse(SpeciesEntity entity) {
        return SpeciesResponse.builder()
                .id(entity.getId())
                .faocode(entity.getFaocode())
                .commonName(entity.getCommonName())
                .scientificName(entity.getScientificName())
                .active(entity.getActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
