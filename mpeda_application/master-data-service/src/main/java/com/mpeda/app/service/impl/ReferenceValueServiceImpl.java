package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.ReferenceValueRequest;
import com.mpeda.app.dto.response.ReferenceValueResponse;
import com.mpeda.app.entity.ReferenceValueEntity;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.ReferenceValueRepository;
import com.mpeda.app.service.ReferenceValueService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReferenceValueServiceImpl implements ReferenceValueService {

    private final ReferenceValueRepository referenceValueRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ReferenceValueResponse> getReferenceValues(String type, Boolean active) {
        log.debug("Fetching reference values type='{}', active={}", type, active);
        List<ReferenceValueEntity> list;
        if (StringUtils.hasText(type)) {
            if (active != null && active) {
                list = referenceValueRepository.findByTypeAndActiveTrueOrderBySortOrderAsc(type.trim());
            } else {
                list = referenceValueRepository.findByTypeOrderBySortOrderAsc(type.trim());
            }
        } else {
            if (active != null && active) {
                list = referenceValueRepository.findByActiveTrueOrderBySortOrderAsc();
            } else {
                list = referenceValueRepository.findAll();
            }
        }
        return list.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ReferenceValueResponse createReferenceValue(ReferenceValueRequest request) {
        log.info("Creating reference value type: {}, code: {}", request.getType(), request.getCode());
        ReferenceValueEntity entity = ReferenceValueEntity.builder()
                .type(request.getType().trim())
                .code(request.getCode().trim())
                .label(request.getLabel().trim())
                .sortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0)
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        ReferenceValueEntity saved = referenceValueRepository.save(entity);
        log.info("Successfully created reference value ID: {}", saved.getId());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public ReferenceValueResponse updateReferenceValue(UUID id, ReferenceValueRequest request) {
        log.info("Updating reference value ID: {}", id);
        ReferenceValueEntity entity = referenceValueRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reference value not found with ID: " + id));

        entity.setType(request.getType().trim());
        entity.setCode(request.getCode().trim());
        entity.setLabel(request.getLabel().trim());
        if (request.getSortOrder() != null) {
            entity.setSortOrder(request.getSortOrder());
        }
        if (request.getActive() != null) {
            entity.setActive(request.getActive());
        }

        ReferenceValueEntity updated = referenceValueRepository.save(entity);
        log.info("Successfully updated reference value ID: {}", updated.getId());
        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public ReferenceValueResponse getReferenceValueById(UUID id) {
        ReferenceValueEntity entity = referenceValueRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reference value not found with ID: " + id));
        return mapToResponse(entity);
    }

    private ReferenceValueResponse mapToResponse(ReferenceValueEntity entity) {
        return ReferenceValueResponse.builder()
                .id(entity.getId())
                .type(entity.getType())
                .code(entity.getCode())
                .label(entity.getLabel())
                .sortOrder(entity.getSortOrder())
                .active(entity.getActive())
                .build();
    }
}
