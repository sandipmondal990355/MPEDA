package com.mpeda.app.entity;

import com.mpeda.app.enums.LotStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "lots",
        uniqueConstraints = @UniqueConstraint(name = "ux_lots_lot_no", columnNames = "lot_no"),
        indexes = {
                @Index(name = "ix_lots_landing_id", columnList = "landing_id"),
                @Index(name = "ix_lots_status", columnList = "status")
        }
)
@Check(constraints = "quantity > 0 AND status IN ('CREATED','AVAILABLE','PARTIALLY_ALLOCATED','FULLY_ALLOCATED','CLOSED')")
@Getter @Setter @NoArgsConstructor
public class Lot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "lot_no", nullable = false, length = 80, unique = true)
    private String lotNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "landing_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_lots_landing"))
    private Landing landing;

    @Column(name = "quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit", nullable = false, length = 20)
    @ColumnDefault("'KG'")
    private String unit = "KG";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @ColumnDefault("'CREATED'")
    private LotStatus status = LotStatus.CREATED;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @OneToMany(mappedBy = "lot", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    private List<LotItem> items = new ArrayList<>();

    public void addItem(LotItem item) {
        items.add(item);
        item.setLot(this);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Lot l && id != null && id.equals(l.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}
