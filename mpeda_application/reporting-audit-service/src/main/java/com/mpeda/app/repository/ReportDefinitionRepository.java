package com.mpeda.app.repository;

import com.mpeda.app.entity.ReportDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ReportDefinitionRepository extends JpaRepository<ReportDefinition, UUID> {

    Optional<ReportDefinition> findByReportCodeAndActiveTrue(String reportCode);
}
