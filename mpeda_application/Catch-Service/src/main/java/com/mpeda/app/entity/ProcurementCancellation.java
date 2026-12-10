package com.mpeda.app.entity;

import com.mpeda.app.enums.ProcurementStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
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
        name = "procurement_cancellations",
        indexes = {
                @Index(name = "idx_procurement_cancellations_cancelled_at", columnList = "cancelled_at"),
                @Index(name = "idx_procurement_cancellations_vessel_trip", columnList = "vessel_id, trip_id"),
                @Index(name = "idx_procurement_cancellations_catch_id", columnList = "catch_id"),
                @Index(name = "idx_procurement_cancellations_buyer_id", columnList = "buyer_id"),
                @Index(name = "idx_procurement_cancellations_seller_id", columnList = "seller_id"),
                @Index(name = "idx_procurement_cancellations_captain_id", columnList = "captain_id"),
                @Index(name = "idx_procurement_cancellations_canceled_by", columnList = "canceled_by"),
                @Index(name = "idx_procurement_cancellations_species_id", columnList = "species_id")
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

    /** Buyer stakeholder UUID (AGENT or EXPORTER). */
    @Column(name = "buyer_id")
    private UUID buyerId;

    /** Seller stakeholder UUID (vessel operator / captain / owner). */
    @Column(name = "seller_id")
    private UUID sellerId;

    /** Optional captain stakeholder UUID (Identity-Service user UUID). */
    @Column(name = "captain_id")
    private UUID captainId;

    /** Stakeholder UUID who cancelled this procurement (null on automatic expiry). */
    @Column(name = "canceled_by")
    private UUID canceledBy;

    /** Master species UUID; logical reference. */
    @Column(name = "species_id")
    private UUID speciesId;

    /** Vessel UUID; logical reference. */
    @Column(name = "vessel_id")
    private UUID vesselId;

    /** Trip UUID; logical reference. */
    @Column(name = "trip_id")
    private UUID tripId;

    /** Source catch record UUID in catch_records. */
    @Column(name = "catch_id")
    private UUID catchId;

    @Column(name = "estimated_weight_by_captain", precision = 14, scale = 3)
    private BigDecimal estimatedWeightByCaptain;

    @Column(name = "actual_weight", precision = 14, scale = 3)
    private BigDecimal actualWeight;

    @Column(name = "variance", precision = 14, scale = 3)
    private BigDecimal variance;

    @Column(name = "available_quantity", precision = 14, scale = 3)
    private BigDecimal availableQuantity;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "reasons", columnDefinition = "text[]", nullable = false)
    private List<String> reasons = new ArrayList<>();

    @Column(name = "comment", columnDefinition = "text")
    private String comment;

    @Column(name = "status", nullable = false, length = 50)
    @ColumnDefault("'CANCELLED'")
    private String status = ProcurementStatus.CANCELLED.name();

    @Column(name = "cancelled_reason", columnDefinition = "text", nullable = false)
    private String cancelledReason;

    @Column(name = "locked_at")
    private OffsetDateTime lockedAt;

    @Column(name = "locked_until")
    private OffsetDateTime lockedUntil;

    @Column(name = "confirmed_at")
    private OffsetDateTime confirmedAt;

    @Column(name = "cancelled_at", nullable = false)
    private OffsetDateTime cancelledAt;

    @Column(name = "created_at")
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @Override
    public boolean equals(Object o) {
        return o instanceof ProcurementCancellation pc && id != null && id.equals(pc.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
