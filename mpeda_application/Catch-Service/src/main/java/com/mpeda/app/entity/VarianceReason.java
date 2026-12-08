package com.mpeda.app.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
        name = "variance_reasons",
        uniqueConstraints = @UniqueConstraint(name = "ux_variance_reasons_reason", columnNames = "reason")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VarianceReason {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "reason", nullable = false, unique = true, length = 255)
    private String reason;

    @Override
    public boolean equals(Object o) {
        return o instanceof VarianceReason v && id != null && id.equals(v.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
