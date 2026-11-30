package com.mpeda.app.repository;

import com.mpeda.app.entity.VehicleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface VehicleRepository extends JpaRepository<VehicleEntity, UUID>, JpaSpecificationExecutor<VehicleEntity> {
    Optional<VehicleEntity> findByRegistrationNo(String registrationNo);
    boolean existsByRegistrationNo(String registrationNo);
    boolean existsByRegistrationNoAndIdNot(String registrationNo, UUID id);
}
