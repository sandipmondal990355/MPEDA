package com.mpeda.app.repository;

import com.mpeda.app.entity.CatchLot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CatchLotRepository extends JpaRepository<CatchLot, UUID> {

    @Query("""
            select c from CatchLot c
            where c.tripId = :tripId
              and (:agentId is null or c.buyerId = :agentId)
            order by c.createdAt desc
            """)
    List<CatchLot> findByTripIdAndOptionalAgentId(@Param("tripId") UUID tripId,
                                                  @Param("agentId") UUID agentId);

    boolean existsByLotNo(String lotNo);
}
