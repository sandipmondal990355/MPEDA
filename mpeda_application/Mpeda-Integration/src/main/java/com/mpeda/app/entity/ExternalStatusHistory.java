package com.mpeda.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "external_status_history",
        indexes = {
                @Index(name = "idx_external_status_history_submission_id", columnList = "submission_id"),
                @Index(name = "idx_external_status_history_external_status", columnList = "external_status"),
                @Index(name = "idx_external_status_history_received_at", columnList = "received_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class ExternalStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_external_status_history_submission"))
    private Submission submission;

    @Column(name = "external_status", nullable = false, length = 80)
    private String externalStatus;

    @Column(name = "message", length = 1000)
    private String message;

    @CreationTimestamp
    @Column(name = "received_at", nullable = false, updatable = false)
    private OffsetDateTime receivedAt;

    @Override
    public boolean equals(Object o) {
        return o instanceof ExternalStatusHistory h && id != null && id.equals(h.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}
