package com.mpeda.app.entity;

import com.mpeda.app.entity.enums.ProcurementStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "procurements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProcurementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(name = "procurement_no", nullable = false, unique = true, length = 80)
    private String procurementNo;

    @Column(name = "seller_id", nullable = false)
    private UUID sellerId;

    @Column(name = "buyer_id", nullable = false)
    private UUID buyerId;

    @Column(name = "procurement_date", nullable = false)
    @Builder.Default
    private OffsetDateTime procurementDate = OffsetDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private ProcurementStatus status = ProcurementStatus.DRAFT;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @OneToMany(mappedBy = "procurement", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ProcurementItemEntity> items = new ArrayList<>();

    @OneToMany(mappedBy = "procurement", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<PurchaseEvidenceEntity> evidenceList = new ArrayList<>();

    public void addItem(ProcurementItemEntity item) {
        items.add(item);
        item.setProcurement(this);
    }

    public void addEvidence(PurchaseEvidenceEntity evidence) {
        evidenceList.add(evidence);
        evidence.setProcurement(this);
    }
}
