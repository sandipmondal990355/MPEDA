package com.mpeda.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.ColumnTransformer;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "traceability_snapshots")
@Getter
@Setter
@NoArgsConstructor
public class TraceabilitySnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "lot_id", nullable = false)
    private UUID lotId;

    @Column(name = "snapshot_at", nullable = false)
    private OffsetDateTime snapshotAt;

    @Column(name = "snapshot_json", nullable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    private String snapshotJson;

    @Column(name = "checksum", nullable = false, length = 64, columnDefinition = "char(64)")
    private String checksum;

    @PrePersist
    void onCreate() {
        if (snapshotAt == null) {
            snapshotAt = OffsetDateTime.now();
        }
    }
}
