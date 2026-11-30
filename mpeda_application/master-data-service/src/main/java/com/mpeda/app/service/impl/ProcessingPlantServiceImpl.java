package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.ProcessingPlantRequest;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.ProcessingPlantResponse;
import com.mpeda.app.entity.ProcessingPlantEntity;
import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.exception.ResourceAlreadyExistsException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.ProcessingPlantRepository;
import com.mpeda.app.service.ProcessingPlantService;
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
public class ProcessingPlantServiceImpl implements ProcessingPlantService {

    private final ProcessingPlantRepository plantRepository;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ProcessingPlantResponse> listPlants(String search, GeneralStatus status, Pageable pageable) {
        log.debug("Listing processing plants search='{}', status={}", search, status);
        Specification<ProcessingPlantEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                Predicate codeMatch = cb.like(cb.lower(root.get("code")), pattern);
                Predicate nameMatch = cb.like(cb.lower(root.get("name")), pattern);
                predicates.add(cb.or(codeMatch, nameMatch));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ProcessingPlantEntity> page = plantRepository.findAll(spec, pageable);
        return PagedResponse.fromPage(page.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public ProcessingPlantResponse createPlant(ProcessingPlantRequest request) {
        log.info("Creating processing plant code: {}", request.getCode());
        if (plantRepository.existsByCode(request.getCode())) {
            throw new ResourceAlreadyExistsException("Processing plant with code '" + request.getCode() + "' already exists.");
        }

        ProcessingPlantEntity entity = ProcessingPlantEntity.builder()
                .code(request.getCode().trim())
                .name(request.getName().trim())
                .licenseNo(StringUtils.hasText(request.getLicenseNo()) ? request.getLicenseNo().trim() : null)
                .address(request.getAddress())
                .status(request.getStatus() != null ? request.getStatus() : GeneralStatus.ACTIVE)
                .build();

        ProcessingPlantEntity saved = plantRepository.save(entity);
        log.info("Successfully created plant ID: {}", saved.getId());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public ProcessingPlantResponse updatePlant(UUID id, ProcessingPlantRequest request) {
        log.info("Updating processing plant ID: {}", id);
        ProcessingPlantEntity entity = plantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Processing plant not found with ID: " + id));

        if (plantRepository.existsByCodeAndIdNot(request.getCode(), id)) {
            throw new ResourceAlreadyExistsException("Another processing plant with code '" + request.getCode() + "' already exists.");
        }

        entity.setCode(request.getCode().trim());
        entity.setName(request.getName().trim());
        entity.setLicenseNo(StringUtils.hasText(request.getLicenseNo()) ? request.getLicenseNo().trim() : null);
        entity.setAddress(request.getAddress());
        if (request.getStatus() != null) {
            entity.setStatus(request.getStatus());
        }

        ProcessingPlantEntity updated = plantRepository.save(entity);
        log.info("Successfully updated plant ID: {}", updated.getId());
        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public ProcessingPlantResponse getPlantById(UUID id) {
        ProcessingPlantEntity entity = plantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Processing plant not found with ID: " + id));
        return mapToResponse(entity);
    }

    private ProcessingPlantResponse mapToResponse(ProcessingPlantEntity entity) {
        return ProcessingPlantResponse.builder()
                .id(entity.getId())
                .code(entity.getCode())
                .name(entity.getName())
                .licenseNo(entity.getLicenseNo())
                .address(entity.getAddress())
                .status(entity.getStatus())
                .build();
    }
}
