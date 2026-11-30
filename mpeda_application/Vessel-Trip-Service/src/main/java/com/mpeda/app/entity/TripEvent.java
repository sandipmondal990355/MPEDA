package com.mpeda.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(
        name = "trip_events",
        uniqueConstraints = @UniqueConstraint(name = "ux_trip_events_client_tx", columnNames = "client_transaction_id"),
        indexes = {
                @Index(name = "ix_trip_events_trip_id", columnList = "trip_id"),
                @Index(name = "ix_trip_events_event_type", columnList = "event_type"),
                @Index(name = "ix_trip_events_event_at", columnList = "event_at"),
                @Index(name = "ix_trip_events_actor_user_id", columnList = "actor_user_id")
        }
)
@Getter @Setter
public class TripEvent {

    public TripEvent() {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_trip_events_trip"))
    private Trip trip;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "event_at", nullable = false)
    private OffsetDateTime eventAt;

    /** Identity user ID; logical reference. */
    @Column(name = "actor_user_id")
    private UUID actorUserId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload_json", columnDefinition = "jsonb")
    private Map<String, Object> payloadJson;

    /** Offline idempotency key (unique; nullable). */
    @Column(name = "client_transaction_id", length = 100, unique = true)
    private String clientTransactionId;

    @Override
    public boolean equals(Object o) {
        return o instanceof TripEvent e && id != null && id.equals(e.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}