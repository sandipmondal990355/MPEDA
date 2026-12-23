package com.mpeda.app.repository;

import com.mpeda.app.entity.ExporterAgent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExporterAgentRepository extends JpaRepository<ExporterAgent, UUID> {

    List<ExporterAgent> findByExporterUserIdAndIsDeletedFalse(String exporterUserId);

    Optional<ExporterAgent> findByExporterUserIdAndAgentUserId(String exporterUserId, String agentUserId);

    boolean existsByExporterUserIdAndAgentUserIdAndIsDeletedFalse(String exporterUserId, String agentUserId);
}
