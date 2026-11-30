package com.mpeda.app.repository;

import com.mpeda.app.entity.ExporterEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExporterRepository extends JpaRepository<ExporterEntity, UUID>, JpaSpecificationExecutor<ExporterEntity> {
    Optional<ExporterEntity> findByCode(String code);
    boolean existsByCode(String code);
    boolean existsByCodeAndIdNot(String code, UUID id);
}
