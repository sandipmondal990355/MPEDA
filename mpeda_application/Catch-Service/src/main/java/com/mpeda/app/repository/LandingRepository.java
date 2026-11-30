package com.mpeda.app.repository;

import com.mpeda.app.entity.Landing;
import com.mpeda.app.enums.LandingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LandingRepository extends JpaRepository<Landing, UUID> {

    Optional<Landing> findFirstByTripIdAndLandingCentreIdAndLandedAt(
            UUID tripId, UUID landingCentreId, OffsetDateTime landedAt);

    boolean existsByTripIdAndLandingCentreIdAndStatus(
            UUID tripId, UUID landingCentreId, LandingStatus status);

    @Query("""
           select l from Landing l
           where (:tripId is null or l.tripId = :tripId)
             and (:landingCentreId is null or l.landingCentreId = :landingCentreId)
             and (:status is null or l.status = :status)
           """)
    Page<Landing> search(@Param("tripId") UUID tripId,
                         @Param("landingCentreId") UUID landingCentreId,
                         @Param("status") LandingStatus status,
                         Pageable pageable);

}
