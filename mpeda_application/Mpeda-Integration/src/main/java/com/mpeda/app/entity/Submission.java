package com.mpeda.app.entity;

import com.mpeda.app.enums.SubmissionStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "submissions",
        indexes = {
                @Index(name = "idx_submissions_entity_type", columnList = "entity_type"),
                @Index(name = "idx_submissions_entity_id", columnList = "entity_id"),
                @Index(name = "idx_submissions_status", columnList = "status")
        }
)
@Check(constraints = "status IN ('CREATED','QUEUED','SUBMITTED','ACKNOWLEDGED','REJECTED','RETRYING','FAILED')")
@Getter
@Setter
@NoArgsConstructor
public class Submission {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Internal submission number. */
    @Column(name = "submission_no", nullable = false, length = 80, unique = true)
    private String submissionNo;

    /** Source entity type, e.g. CATCH, LANDING, LOT. */
    @Column(name = "entity_type", nullable = false, length = 60)
    private String entityType;

    /** Source entity ID; logical reference. */
    @Column(name = "entity_id", nullable = false)
    private UUID entityId;

    @Column(name = "idempotency_key", nullable = false, length = 120, unique = true)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @ColumnDefault("'CREATED'")
    private SubmissionStatus status = SubmissionStatus.CREATED;

    /** MPEDA reference (unique; nullable until acknowledged). */
    @Column(name = "external_reference", length = 150, unique = true)
    private String externalReference;

    @Column(name = "last_error_code", length = 100)
    private String lastErrorCode;

    @Column(name = "last_error_message", length = 1000)
    private String lastErrorMessage;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SubmissionPayload> payloads = new ArrayList<>();

    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SubmissionAttempt> attempts = new ArrayList<>();

    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ExternalStatusHistory> statusHistory = new ArrayList<>();

    public void addPayload(SubmissionPayload payload) {
        payloads.add(payload);
        payload.setSubmission(this);
    }

    public void addAttempt(SubmissionAttempt attempt) {
        attempts.add(attempt);
        attempt.setSubmission(this);
    }

    public void addStatusHistory(ExternalStatusHistory history) {
        statusHistory.add(history);
        history.setSubmission(this);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Submission s && id != null && id.equals(s.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}