package com.mpeda.app.entity;

import com.mpeda.app.enums.LogisticsLotStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "logistic_lot_status",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_logistic_lot_status_lot_id", columnNames = {"lot_id"})
        },
        indexes = {
                @Index(name = "ix_logistic_lot_status_logistic_id", columnList = "logistic_id"),
                @Index(name = "ix_logistic_lot_status_exporter_id", columnList = "exporter_id"),
                @Index(name = "ix_logistic_lot_status_agent_id", columnList = "agent_id"),
                @Index(name = "ix_logistic_lot_status_status", columnList = "status")
        }
)
@Check(constraints = "status IN ('IN_TRANSIT', 'EXPORTER_ACCEPTED', 'AGENT_ACCEPTED')")
@Getter
@Setter
@NoArgsConstructor
public class LogisticLotStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "logistic_id", nullable = false)
    private UUID logisticId;

    @Column(name = "exporter_id", nullable = false)
    private UUID exporterId;

    @Column(name = "agent_id", nullable = false)
    private UUID agentId;

    @Column(name = "lot_id", nullable = false, length = 100)
    private String lotId;

    @Column(name = "accepted_quantity", precision = 12, scale = 3)
    private BigDecimal acceptedQuantity;

    @Column(name = "accepted_at")
    private OffsetDateTime acceptedAt;

    @Column(name = "approved_at")
    private OffsetDateTime approvedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private LogisticsLotStatus status;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
