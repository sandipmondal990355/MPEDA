package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.ExporterRequest;
import com.mpeda.app.dto.response.ExporterResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.entity.ExporterEntity;
import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.exception.ResourceAlreadyExistsException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.ExporterRepository;
import com.mpeda.app.service.ExporterService;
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
public class ExporterServiceImpl implements ExporterService {

    private final ExporterRepository exporterRepository;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ExporterResponse> listExporters(String search, GeneralStatus status, Pageable pageable) {
        log.debug("Listing exporters search='{}', status={}", search, status);
        Specification<ExporterEntity> spec = (root, query, cb) -> {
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

        Page<ExporterEntity> page = exporterRepository.findAll(spec, pageable);
        return PagedResponse.fromPage(page.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public ExporterResponse createExporter(ExporterRequest request) {
        log.info("Creating exporter code: {}", request.getCode());
        if (exporterRepository.existsByCode(request.getCode())) {
            throw new ResourceAlreadyExistsException("Exporter with code '" + request.getCode() + "' already exists.");
        }

        ExporterEntity entity = ExporterEntity.builder()
                .code(request.getCode().trim())
                .name(request.getName().trim())
                .licenseNo(StringUtils.hasText(request.getLicenseNo()) ? request.getLicenseNo().trim() : null)
                .address(request.getAddress())
                .status(request.getStatus() != null ? request.getStatus() : GeneralStatus.ACTIVE)
                .build();

        ExporterEntity saved = exporterRepository.save(entity);
        log.info("Successfully created exporter ID: {}", saved.getId());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public ExporterResponse updateExporter(UUID id, ExporterRequest request) {
        log.info("Updating exporter ID: {}", id);
        ExporterEntity entity = exporterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exporter not found with ID: " + id));

        if (exporterRepository.existsByCodeAndIdNot(request.getCode(), id)) {
            throw new ResourceAlreadyExistsException("Another exporter with code '" + request.getCode() + "' already exists.");
        }

        entity.setCode(request.getCode().trim());
        entity.setName(request.getName().trim());
        entity.setLicenseNo(StringUtils.hasText(request.getLicenseNo()) ? request.getLicenseNo().trim() : null);
        entity.setAddress(request.getAddress());
        if (request.getStatus() != null) {
            entity.setStatus(request.getStatus());
        }

        ExporterEntity updated = exporterRepository.save(entity);
        log.info("Successfully updated exporter ID: {}", updated.getId());
        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public ExporterResponse getExporterById(UUID id) {
        ExporterEntity entity = exporterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exporter not found with ID: " + id));
        return mapToResponse(entity);
    }

    private ExporterResponse mapToResponse(ExporterEntity entity) {
        return ExporterResponse.builder()
                .id(entity.getId())
                .code(entity.getCode())
                .name(entity.getName())
                .licenseNo(entity.getLicenseNo())
                .address(entity.getAddress())
                .status(entity.getStatus())
                .build();
    }
}
