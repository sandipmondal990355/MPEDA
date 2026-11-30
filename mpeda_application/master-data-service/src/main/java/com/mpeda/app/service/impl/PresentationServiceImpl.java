package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.PresentationRequest;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.PresentationResponse;
import com.mpeda.app.entity.PresentationEntity;
import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.exception.ResourceAlreadyExistsException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.PresentationRepository;
import com.mpeda.app.service.PresentationService;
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
public class PresentationServiceImpl implements PresentationService {

    private static final String NO_PREFIX = "PRSN-";

    private final PresentationRepository presentationRepository;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<PresentationResponse> listPresentations(String name, GeneralStatus status, Pageable pageable) {
        log.debug("Listing presentations name='{}', status={}", name, status);
        Specification<PresentationEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(name)) {
                predicates.add(cb.like(cb.lower(root.get("presentationName")), "%" + name.trim().toLowerCase() + "%"));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<PresentationEntity> page = presentationRepository.findAll(spec, pageable);
        return PagedResponse.fromPage(page.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public PresentationResponse createPresentation(PresentationRequest request) {
        String name = request.getPresentationName().trim();
        log.info("Creating presentation: {}", name);

        if (presentationRepository.existsByPresentationNameIgnoreCase(name)) {
            throw new ResourceAlreadyExistsException("Presentation '" + name + "' already exists.");
        }

        PresentationEntity entity = PresentationEntity.builder()
                .presentationNo(generatePresentationNo())
                .presentationName(name)
                .status(request.getStatus() != null ? request.getStatus() : GeneralStatus.ACTIVE)
                .build();

        PresentationEntity saved = presentationRepository.save(entity);
        log.info("Successfully created presentation {} (ID: {})", saved.getPresentationNo(), saved.getId());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public PresentationResponse updatePresentation(UUID id, PresentationRequest request) {
        log.info("Updating presentation ID: {}", id);
        PresentationEntity entity = presentationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Presentation not found with ID: " + id));

        String name = request.getPresentationName().trim();
        if (presentationRepository.existsByPresentationNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResourceAlreadyExistsException("Another presentation named '" + name + "' already exists.");
        }

        entity.setPresentationName(name);
        if (request.getStatus() != null) {
            entity.setStatus(request.getStatus());
        }

        PresentationEntity updated = presentationRepository.save(entity);
        log.info("Successfully updated presentation ID: {}", updated.getId());
        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public PresentationResponse getPresentationById(UUID id) {
        PresentationEntity entity = presentationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Presentation not found with ID: " + id));
        return mapToResponse(entity);
    }

    /** PRSN-01, PRSN-02 ... PRSN-99, PRSN-100 (grows past two digits automatically). */
    private String generatePresentationNo() {
        return String.format("%s%02d", NO_PREFIX, presentationRepository.nextPresentationSeq());
    }

    private PresentationResponse mapToResponse(PresentationEntity entity) {
        return PresentationResponse.builder()
                .id(entity.getId())
                .presentationNo(entity.getPresentationNo())
                .presentationName(entity.getPresentationName())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}