package com.mpeda.app.entity;

import com.mpeda.app.enums.ProcurementStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "procurement_cancellations",
        indexes = {
                @Index(name = "idx_procurement_cancellations_cancelled_at", columnList = "cancelled_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class ProcurementCancellation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Logical reference to the cancelled procurement UUID (row is removed from procurement). */
    @Column(name = "procurement_id", nullable = false, unique = true)
    private UUID procurementId;

    @Column(name = "status", nullable = false, length = 30)
    @ColumnDefault("'CANCELLED'")
    private String status = ProcurementStatus.CANCELLED.name();

    @Column(name = "cancelled_reason", columnDefinition = "text", nullable = false)
    private String cancelledReason;

    @Column(name = "cancelled_at", nullable = false)
    private OffsetDateTime cancelledAt;

    @Override
    public boolean equals(Object o) {
        return o instanceof ProcurementCancellation pc && id != null && id.equals(pc.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
