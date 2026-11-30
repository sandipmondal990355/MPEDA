package com.mpeda.app.repository;

import com.mpeda.app.entity.AuditEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID>, JpaSpecificationExecutor<AuditEvent> {

    Optional<AuditEvent> findByCorrelationIdAndActionAndEntityTypeAndEntityId(
            String correlationId, String action, String entityType, UUID entityId);

    /** Pass a PageRequest that carries the sort and the maximum number of rows. */
    List<AuditEvent> findByEntityTypeAndEntityId(String entityType, UUID entityId, Pageable pageable);
}
