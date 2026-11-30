package com.mpeda.app.repository;

import com.mpeda.app.entity.Submission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SubmissionRepository extends JpaRepository<Submission, UUID> {

    Optional<Submission> findByIdempotencyKey(String idempotencyKey);

    Optional<Submission> findByExternalReference(String externalReference);

    List<Submission> findByExternalReferenceIsNotNullAndCreatedAtBetween(OffsetDateTime from, OffsetDateTime to);
}
