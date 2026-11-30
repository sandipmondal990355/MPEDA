package com.mpeda.app.repository;

import com.mpeda.app.entity.ProcurementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProcurementRepository extends JpaRepository<ProcurementEntity, UUID>, JpaSpecificationExecutor<ProcurementEntity> {

    Optional<ProcurementEntity> findByProcurementNo(String procurementNo);

    boolean existsByProcurementNo(String procurementNo);
}
