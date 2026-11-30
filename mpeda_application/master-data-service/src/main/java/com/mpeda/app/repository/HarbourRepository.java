package com.mpeda.app.repository;

import com.mpeda.app.entity.HarbourEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface HarbourRepository extends JpaRepository<HarbourEntity, UUID>, JpaSpecificationExecutor<HarbourEntity> {
    Optional<HarbourEntity> findByCode(String code);
    boolean existsByCode(String code);
    boolean existsByCodeAndIdNot(String code, UUID id);
}
