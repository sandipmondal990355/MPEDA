package com.mpeda.app.repository;

import com.mpeda.app.entity.FishingGearEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface FishingGearRepository extends JpaRepository<FishingGearEntity, UUID>, JpaSpecificationExecutor<FishingGearEntity> {
    Optional<FishingGearEntity> findByCode(String code);
    boolean existsByCode(String code);
    boolean existsByCodeAndIdNot(String code, UUID id);
}
