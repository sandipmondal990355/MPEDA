package com.mpeda.app.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(
        name = "vessel_profiles",
        uniqueConstraints = @UniqueConstraint(name = "ux_vessel_profiles_vessel_id", columnNames = "vessel_id"),
        indexes = {
                @Index(name = "ix_vessel_profiles_owner_id", columnList = "owner_id"),
                @Index(name = "ix_vessel_profiles_master_user_id", columnList = "master_user_id")
        }
)
@Getter
@Setter
public class VesselProfile {

    public VesselProfile() {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Master data vessel ID; logical reference. */
    @Column(name = "vessel_id", nullable = false, updatable = false, unique = true)
    private UUID vesselId;

    /** Identity owner ID; logical reference. */
    @Column(name = "owner_id")
    private UUID ownerId;

    /** Identity master ID; logical reference. */
    @Column(name = "master_user_id")
    private UUID masterUserId;

    @Column(name = "license_no", length = 100)
    private String licenseNo;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "snapshot_json", nullable = false, columnDefinition = "jsonb")
    @ColumnDefault("'{}'")
    private Map<String, Object> snapshotJson = new HashMap<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Override
    public boolean equals(Object o) {
        return o instanceof VesselProfile v && id != null && id.equals(v.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}