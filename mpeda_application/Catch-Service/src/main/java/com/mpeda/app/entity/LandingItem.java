package com.mpeda.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(
        name = "landing_items",
        indexes = {
                @Index(name = "ix_landing_items_landing_id", columnList = "landing_id"),
                @Index(name = "ix_landing_items_catch_id", columnList = "catch_id")
        }
)
@Check(constraints = "quantity > 0")
@Getter @Setter @NoArgsConstructor
public class LandingItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "landing_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_landing_items_landing"))
    private Landing landing;

    /** Catch ID; logical reference. */
    @Column(name = "catch_id", nullable = false)
    private UUID catchId;

    @Column(name = "quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit", nullable = false, length = 20)
    @ColumnDefault("'KG'")
    private String unit = "KG";

    @Override
    public boolean equals(Object o) {
        return o instanceof LandingItem i && id != null && id.equals(i.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}