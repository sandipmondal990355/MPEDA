package com.mpeda.app.repository;

import com.mpeda.app.entity.Logistics;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface LogisticsRepository extends JpaRepository<Logistics, UUID> {

    @Query(value = """
            SELECT * FROM logistics l
            WHERE l.agent_id = :agentId
              AND l.lots && string_to_array(:lotIdsCsv, ',')
            ORDER BY l.updated_at DESC, l.created_at DESC
            """, nativeQuery = true)
    List<Logistics> findLatestByAgentIdAndLotIds(@Param("agentId") UUID agentId,
                                                 @Param("lotIdsCsv") String lotIdsCsv);

    @Query(value = """
            SELECT * FROM logistics l
            WHERE l.agent_id IN (:agentIds)
              AND l.lots && string_to_array(:lotIdsCsv, ',')
            ORDER BY l.updated_at DESC, l.created_at DESC
            """, nativeQuery = true)
    List<Logistics> findLatestByAgentIdsAndLotIds(@Param("agentIds") Collection<UUID> agentIds,
                                                  @Param("lotIdsCsv") String lotIdsCsv);
}
