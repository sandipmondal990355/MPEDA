package com.mpeda.app.repository;

import com.mpeda.app.entity.QuantityBalanceEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface QuantityBalanceRepository extends JpaRepository<QuantityBalanceEntity, UUID>, JpaSpecificationExecutor<QuantityBalanceEntity> {

    Optional<QuantityBalanceEntity> findBySourceLotId(UUID sourceLotId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT qb FROM QuantityBalanceEntity qb WHERE qb.sourceLotId = :sourceLotId")
    Optional<QuantityBalanceEntity> findBySourceLotIdForUpdate(@Param("sourceLotId") UUID sourceLotId);
}
