package com.mpeda.app.repository;

import com.mpeda.app.entity.Lot;
import com.mpeda.app.enums.LotStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface LotRepository extends JpaRepository<Lot, UUID> {

    Optional<Lot> findByLotNo(String lotNo);

    boolean existsByLandingId(UUID landingId);

    @Query("""
           select l from Lot l
           where (:landingId is null or l.landing.id = :landingId)
             and (:status is null or l.status = :status)
           """)
    Page<Lot> search(@Param("landingId") UUID landingId,
                     @Param("status") LotStatus status,
                     Pageable pageable);

}
