package com.mpeda.app.repository;

import com.mpeda.app.entity.QuantityLedgerEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface QuantityLedgerRepository extends JpaRepository<QuantityLedgerEntity, UUID>, JpaSpecificationExecutor<QuantityLedgerEntity> {

    Page<QuantityLedgerEntity> findBySourceLotId(UUID sourceLotId, Pageable pageable);
}
