package com.mpeda.app.repository;

import com.mpeda.app.entity.LotItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface LotItemRepository extends JpaRepository<LotItem, UUID> {

    @Query("""
           select i.catchId, sum(i.quantity) from LotItem i
           where i.lot.landing.id = :landingId and i.lot.id <> :excludeLotId
           group by i.catchId
           """)
    List<Object[]> allocatedByCatch(@Param("landingId") UUID landingId,
                                    @Param("excludeLotId") UUID excludeLotId);

    @Query("""
           select count(i) > 0 from LotItem i
           where i.lot.landing.id = :landingId and i.catchId = :catchId
           """)
    boolean existsAllocation(@Param("landingId") UUID landingId, @Param("catchId") UUID catchId);

}
