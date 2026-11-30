package com.mpeda.app.repository;

import com.mpeda.app.entity.SubmissionAttempt;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface SubmissionAttemptRepository extends JpaRepository<SubmissionAttempt, UUID> {

    long countBySubmissionId(UUID submissionId);

    Page<SubmissionAttempt> findBySubmissionId(UUID submissionId, Pageable pageable);


}
