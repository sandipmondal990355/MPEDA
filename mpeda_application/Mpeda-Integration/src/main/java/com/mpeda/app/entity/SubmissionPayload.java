package com.mpeda.app.entity;

import com.mpeda.app.enums.PayloadFormat;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "submission_payloads",
        indexes = @Index(name = "idx_submission_payloads_submission_id", columnList = "submission_id")
)
@Check(constraints = "format IN ('JSON','XML','CSV')")
@Getter
@Setter
@NoArgsConstructor
public class SubmissionPayload {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_submission_payloads_submission"))
    private Submission submission;

    @Column(name = "payload_version", nullable = false)
    @ColumnDefault("1")
    private Integer payloadVersion = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false, length = 20)
    @ColumnDefault("'JSON'")
    private PayloadFormat format = PayloadFormat.JSON;

    /** Payload storage URI. */
    @Column(name = "payload_uri", nullable = false, length = 1000)
    private String payloadUri;

    /** SHA-256 checksum as 64 hex characters. */
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "sha256", nullable = false, length = 64, columnDefinition = "char(64)")
    private String sha256;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Override
    public boolean equals(Object o) {
        return o instanceof SubmissionPayload p && id != null && id.equals(p.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}
