package com.mpeda.app.repository;

import com.mpeda.app.entity.SubmissionPayload;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SubmissionPayloadRepository extends JpaRepository<SubmissionPayload, UUID> {

    Optional<SubmissionPayload> findFirstBySubmissionIdOrderByPayloadVersionDesc(UUID submissionId);

}
