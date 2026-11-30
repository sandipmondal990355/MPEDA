package com.mpeda.app.repository;

import com.mpeda.app.entity.PurchaseEvidenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PurchaseEvidenceRepository extends JpaRepository<PurchaseEvidenceEntity, UUID> {

    List<PurchaseEvidenceEntity> findByProcurementId(UUID procurementId);
}
