package com.mpeda.app.repository;

import com.mpeda.app.entity.ReportRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReportRunRepository extends JpaRepository<ReportRun, UUID> {
}
