package com.mpeda.app.repository;

import com.mpeda.app.entity.ProcurementCancellation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProcurementCancellationRepository extends JpaRepository<ProcurementCancellation, UUID> {

    Optional<ProcurementCancellation> findByProcurementId(UUID procurementId);

    boolean existsByProcurementId(UUID procurementId);

    List<ProcurementCancellation> findAllByOrderByCancelledAtDesc();
}
