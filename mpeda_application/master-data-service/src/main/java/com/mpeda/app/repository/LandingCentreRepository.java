package com.mpeda.app.repository;

import com.mpeda.app.entity.LandingCentreEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LandingCentreRepository extends JpaRepository<LandingCentreEntity, UUID>, JpaSpecificationExecutor<LandingCentreEntity> {
    Optional<LandingCentreEntity> findByCode(String code);
    boolean existsByCode(String code);
    boolean existsByCodeAndIdNot(String code, UUID id);
    List<LandingCentreEntity> findByHarbourId(UUID harbourId);
}
