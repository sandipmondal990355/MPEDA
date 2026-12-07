package com.mpeda.app.entity;

import com.mpeda.app.enums.LotStatus;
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
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(
        name = "catch_lots",
        uniqueConstraints = @UniqueConstraint(name = "ux_catch_lots_lot_no", columnNames = "lot_no"),
        indexes = {
                @Index(name = "idx_catch_lots_trip_id", columnList = "trip_id"),
                @Index(name = "idx_catch_lots_vessel_trip", columnList = "vessel_id, trip_id"),
                @Index(name = "idx_catch_lots_species_id", columnList = "species_id"),
                @Index(name = "idx_catch_lots_buyer_id", columnList = "buyer_id"),
                @Index(name = "idx_catch_lots_seller_id", columnList = "seller_id")
        }
)
@Check(constraints = "quantity > 0 AND status IN ('CREATED','AVAILABLE','PARTIALLY_ALLOCATED','FULLY_ALLOCATED','CLOSED')")
@Getter
@Setter
@NoArgsConstructor
public class CatchLot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "lot_no", nullable = false, length = 80, unique = true)
    private String lotNo;

    @Column(name = "vessel_id", nullable = false)
    private UUID vesselId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "vessel_data", nullable = false, columnDefinition = "jsonb")
    @ColumnDefault("'{}'")
    private Map<String, Object> vesselData = new HashMap<>();

    @Column(name = "trip_id", nullable = false)
    private UUID tripId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "trip_data", nullable = false, columnDefinition = "jsonb")
    @ColumnDefault("'{}'")
    private Map<String, Object> tripData = new HashMap<>();

    @Column(name = "species_id", nullable = false)
    private UUID speciesId;

    @Column(name = "quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit", nullable = false, length = 20)
    @ColumnDefault("'KG'")
    private String unit = "KG";

    @Column(name = "buyer_id", nullable = false)
    private UUID buyerId;

    @Column(name = "seller_id", nullable = false)
    private UUID sellerId;

    @Column(name = "vessel_owner", length = 255)
    private String vesselOwner;

    @Column(name = "lot_date", nullable = false)
    private OffsetDateTime lotDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @ColumnDefault("'CREATED'")
    private LotStatus status = LotStatus.CREATED;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Override
    public boolean equals(Object o) {
        return o instanceof CatchLot l && id != null && id.equals(l.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
