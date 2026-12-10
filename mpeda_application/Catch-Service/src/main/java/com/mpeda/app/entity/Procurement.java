package com.mpeda.app.entity;

import com.mpeda.app.enums.ProcurementStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "procurement",
        indexes = {
                @Index(name = "idx_procurement_vessel_trip", columnList = "vessel_id, trip_id"),
                @Index(name = "idx_procurement_trip_vessel_id", columnList = "trip_id, vessel_id, id"),
                @Index(name = "idx_procurement_catch_id", columnList = "catch_id"),
                @Index(name = "idx_procurement_buyer_id", columnList = "buyer_id"),
                @Index(name = "idx_procurement_seller_id", columnList = "seller_id"),
                @Index(name = "idx_procurement_captain_id", columnList = "captain_id"),
                @Index(name = "idx_procurement_approved_by", columnList = "approved_by"),
                @Index(name = "idx_procurement_species_id", columnList = "species_id"),
                @Index(name = "idx_procurement_status_locked_until", columnList = "status, locked_until")
        }
)
@Check(constraints = "estimated_weight_by_captain > 0 AND actual_weight > 0 AND available_quantity >= 0 AND (status = 'CONFIRMED' OR status LIKE '%_CONFIRMED' OR status = 'RESERVED' OR status LIKE '%_RESERVED' OR status = 'PENDING_APPROVAL' OR status LIKE '%_PENDING_APPROVAL')")
@Getter
@Setter
@NoArgsConstructor
public class Procurement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Buyer stakeholder UUID (AGENT or EXPORTER). */
    @Column(name = "buyer_id", nullable = false)
    private UUID buyerId;

    /** Seller stakeholder UUID (vessel operator / captain / owner). */
    @Column(name = "seller_id", nullable = false)
    private UUID sellerId;

    /** Optional captain stakeholder UUID (Identity-Service user UUID). */
    @Column(name = "captain_id")
    private UUID captainId;

    /** Stakeholder UUID who approved/confirmed this procurement. */
    @Column(name = "approved_by")
    private UUID approvedBy;

    /** Master species UUID; logical reference. */
    @Column(name = "species_id", nullable = false)
    private UUID speciesId;

    /** Vessel UUID; logical reference. */
    @Column(name = "vessel_id", nullable = false)
    private UUID vesselId;

    /** Trip UUID; logical reference. */
    @Column(name = "trip_id", nullable = false)
    private UUID tripId;

    /** Source catch record UUID in catch_records. */
    @Column(name = "catch_id", nullable = false)
    private UUID catchId;

    @Column(name = "estimated_weight_by_captain", nullable = false, precision = 14, scale = 3)
    private BigDecimal estimatedWeightByCaptain;

    @Column(name = "actual_weight", nullable = false, precision = 14, scale = 3)
    private BigDecimal actualWeight;

    @Column(name = "variance", nullable = false, precision = 14, scale = 3)
    private BigDecimal variance;

    @Column(name = "available_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal availableQuantity;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "reasons", columnDefinition = "text[]", nullable = false)
    private List<String> reasons = new ArrayList<>();

    @Column(name = "comment", columnDefinition = "text")
    private String comment;

    @Column(name = "status", nullable = false, length = 50)
    @ColumnDefault("'RESERVED'")
    private String status = ProcurementStatus.RESERVED.name();

    @Column(name = "locked_at")
    private OffsetDateTime lockedAt;

    @Column(name = "locked_until")
    private OffsetDateTime lockedUntil;

    @Column(name = "confirmed_at")
    private OffsetDateTime confirmedAt;

    @Column(name = "lot_id", length = 80)
    private String lotId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Override
    public boolean equals(Object o) {
        return o instanceof Procurement p && id != null && id.equals(p.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
