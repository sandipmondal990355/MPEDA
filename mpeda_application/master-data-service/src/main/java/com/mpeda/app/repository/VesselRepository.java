package com.mpeda.app.repository;

import com.mpeda.app.entity.VesselEntity;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VesselRepository extends JpaRepository<VesselEntity, UUID>, JpaSpecificationExecutor<VesselEntity> {
    List<VesselEntity> findByOwnerId(UUID ownerId, Sort sort);
    Optional<VesselEntity> findByRegistrationNo(String registrationNo);
    boolean existsByRegistrationNo(String registrationNo);
    boolean existsByRegistrationNoAndIdNot(String registrationNo, UUID id);
    boolean existsByImoNoAndIdNot(String imoNo, UUID id);
    boolean existsByLicenseNoAndIdNot(String licenseNo, UUID id);

    //    boolean existsByImoNo(String imoNo);
    boolean existsByLicenseNo(String licenseNo);
}
