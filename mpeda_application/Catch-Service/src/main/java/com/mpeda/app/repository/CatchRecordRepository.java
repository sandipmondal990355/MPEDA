package com.mpeda.app.repository;

import com.mpeda.app.entity.CatchRecord;
import com.mpeda.app.enums.CatchStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CatchRecordRepository extends JpaRepository<CatchRecord, UUID> {

    Optional<CatchRecord> findByClientTransactionId(String clientTransactionId);

    @Query("""
           select c from CatchRecord c
           where (:tripId is null or c.tripId = :tripId)
             and (:haulId is null or c.haulId = :haulId)
             and (:status is null or c.status = :status)
           """)
    Page<CatchRecord> search(@Param("tripId") UUID tripId,
                             @Param("haulId") UUID haulId,
                             @Param("status") CatchStatus status,
                             Pageable pageable);

    @Query("""
       select c from CatchRecord c
       where c.tripId = :tripId
         and (:haulId is null or c.haulId = :haulId)
       order by c.createdAt asc
       """)
    List<CatchRecord> findByTripAndOptionalHaul(@Param("tripId") UUID tripId,
                                                @Param("haulId") UUID haulId);

    @Query("""
       select distinct c from CatchRecord c
       left join fetch c.locations
       where c.tripId = :tripId
         and (:haulId is null or c.haulId = :haulId)
         and (:status is null or c.status = :status)
       order by c.createdAt asc
       """)
    List<CatchRecord> findByTrip(@Param("tripId") UUID tripId,
                                 @Param("haulId") UUID haulId,
                                 @Param("status") CatchStatus status);
}
