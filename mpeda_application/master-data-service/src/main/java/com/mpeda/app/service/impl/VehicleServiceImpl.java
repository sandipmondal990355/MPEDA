package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.VehicleRequest;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.VehicleResponse;
import com.mpeda.app.entity.VehicleEntity;
import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.exception.ResourceAlreadyExistsException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.VehicleRepository;
import com.mpeda.app.service.VehicleService;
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
public class VehicleServiceImpl implements VehicleService {

    private final VehicleRepository vehicleRepository;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<VehicleResponse> listVehicles(String registrationNo, String vehicleType, GeneralStatus status, Pageable pageable) {
        log.debug("Listing vehicles regNo='{}', type='{}', status={}", registrationNo, vehicleType, status);
        Specification<VehicleEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(registrationNo)) {
                predicates.add(cb.like(cb.lower(root.get("registrationNo")), "%" + registrationNo.trim().toLowerCase() + "%"));
            }
            if (StringUtils.hasText(vehicleType)) {
                predicates.add(cb.equal(cb.lower(root.get("vehicleType")), vehicleType.trim().toLowerCase()));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<VehicleEntity> page = vehicleRepository.findAll(spec, pageable);
        return PagedResponse.fromPage(page.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public VehicleResponse createVehicle(VehicleRequest request) {
        log.info("Creating vehicle regNo: {}", request.getRegistrationNo());
        if (vehicleRepository.existsByRegistrationNo(request.getRegistrationNo())) {
            throw new ResourceAlreadyExistsException("Vehicle with registration number '" + request.getRegistrationNo() + "' already exists.");
        }

        VehicleEntity entity = VehicleEntity.builder()
                .registrationNo(request.getRegistrationNo().trim())
                .vehicleType(request.getVehicleType().trim())
                .ownerName(request.getOwnerName().trim())
                .status(request.getStatus() != null ? request.getStatus() : GeneralStatus.ACTIVE)
                .build();

        VehicleEntity saved = vehicleRepository.save(entity);
        log.info("Successfully created vehicle ID: {}", saved.getId());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public VehicleResponse updateVehicle(UUID id, VehicleRequest request) {
        log.info("Updating vehicle ID: {}", id);
        VehicleEntity entity = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with ID: " + id));

        if (vehicleRepository.existsByRegistrationNoAndIdNot(request.getRegistrationNo(), id)) {
            throw new ResourceAlreadyExistsException("Another vehicle with registration number '" + request.getRegistrationNo() + "' already exists.");
        }

        entity.setRegistrationNo(request.getRegistrationNo().trim());
        entity.setVehicleType(request.getVehicleType().trim());
        entity.setOwnerName(request.getOwnerName().trim());
        if (request.getStatus() != null) {
            entity.setStatus(request.getStatus());
        }

        VehicleEntity updated = vehicleRepository.save(entity);
        log.info("Successfully updated vehicle ID: {}", updated.getId());
        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public VehicleResponse getVehicleById(UUID id) {
        VehicleEntity entity = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with ID: " + id));
        return mapToResponse(entity);
    }

    private VehicleResponse mapToResponse(VehicleEntity entity) {
        return VehicleResponse.builder()
                .id(entity.getId())
                .registrationNo(entity.getRegistrationNo())
                .vehicleType(entity.getVehicleType())
                .ownerName(entity.getOwnerName())
                .status(entity.getStatus())
                .build();
    }
}
