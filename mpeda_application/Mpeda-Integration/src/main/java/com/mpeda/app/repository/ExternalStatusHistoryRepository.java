package com.mpeda.app.repository;

import com.mpeda.app.entity.ExternalStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExternalStatusHistoryRepository extends JpaRepository<ExternalStatusHistory, UUID> {

    Optional<ExternalStatusHistory> findFirstBySubmissionIdOrderByReceivedAtDesc(UUID submissionId);

}
