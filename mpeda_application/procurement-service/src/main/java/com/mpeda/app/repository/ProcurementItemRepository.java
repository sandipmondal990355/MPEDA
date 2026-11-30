package com.mpeda.app.repository;

import com.mpeda.app.entity.ProcurementItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ProcurementItemRepository extends JpaRepository<ProcurementItemEntity, UUID> {

    List<ProcurementItemEntity> findByProcurementId(UUID procurementId);
}
