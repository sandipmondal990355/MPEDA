package com.mpeda.app.repository;

import com.mpeda.app.entity.CatchLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CatchLocationRepository extends JpaRepository<CatchLocation, UUID> {

    boolean existsByCatchRecordId(UUID catchId);

    Optional<CatchLocation> findFirstByCatchRecordIdAndCapturedAtAndLatitudeAndLongitude(
            UUID catchId, OffsetDateTime capturedAt, BigDecimal latitude, BigDecimal longitude);

}
