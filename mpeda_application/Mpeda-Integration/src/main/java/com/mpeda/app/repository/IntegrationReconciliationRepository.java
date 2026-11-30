package com.mpeda.app.repository;

import com.mpeda.app.entity.IntegrationReconciliation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface IntegrationReconciliationRepository extends JpaRepository<IntegrationReconciliation, UUID> {
}
