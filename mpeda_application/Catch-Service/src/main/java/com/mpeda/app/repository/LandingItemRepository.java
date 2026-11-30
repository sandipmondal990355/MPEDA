package com.mpeda.app.repository;

import com.mpeda.app.entity.LandingItem;
import com.mpeda.app.enums.LandingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LandingItemRepository extends JpaRepository<LandingItem, UUID> {

    Optional<LandingItem> findByLandingIdAndCatchId(UUID landingId, UUID catchId);

    @Query("""
           select coalesce(sum(i.quantity), 0) from LandingItem i
           where i.catchId = :catchId and i.landing.status <> :excluded
           """)
    BigDecimal sumLandedByCatchId(@Param("catchId") UUID catchId,
                                  @Param("excluded") LandingStatus excluded);

}
