package com.mpeda.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "submission_attempts",
        indexes = {
                @Index(name = "idx_submission_attempts_submission_id", columnList = "submission_id"),
                @Index(name = "idx_submission_attempts_started_at", columnList = "started_at"),
                @Index(name = "idx_submission_attempts_success", columnList = "success")
        }
)
@Check(constraints = "attempt_no > 0")
@Getter
@Setter
@NoArgsConstructor
public class SubmissionAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_submission_attempts_submission"))
    private Submission submission;

    @Column(name = "attempt_no", nullable = false)
    private Integer attemptNo;

    @Column(name = "started_at", nullable = false)
    private OffsetDateTime startedAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    /** External HTTP status. */
    @Column(name = "http_status")
    private Integer httpStatus;

    @Column(name = "response_code", length = 100)
    private String responseCode;

    @Column(name = "response_message", length = 1000)
    private String responseMessage;

    @Column(name = "success", nullable = false)
    @ColumnDefault("false")
    private boolean success = false;

    @Override
    public boolean equals(Object o) {
        return o instanceof SubmissionAttempt a && id != null && id.equals(a.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}
