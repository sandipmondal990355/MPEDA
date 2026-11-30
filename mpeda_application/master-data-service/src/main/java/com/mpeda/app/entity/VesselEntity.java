package com.mpeda.app.entity;

import com.mpeda.app.entity.enums.VesselStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "vessels")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VesselEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "registration_no", nullable = false, unique = true, length = 80)
    private String registrationNo;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "imo_no", unique = true, length = 20)
    private String imoNo;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "flag_country", nullable = false, length = 100)
    @Builder.Default
    private String flagCountry = "INDIA";

    @Column(name = "license_no", unique = true, length = 100)
    private String licenseNo;

    @Column(name = "call_sign", length = 50)
    private String callSign;

//    @Column(name = "fishing_gear", length = 150)
//    private String fishingGear;
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "fishing_gear", columnDefinition = "uuid[]", nullable = false)
    @Builder.Default
    private List<UUID> fishingGear = new ArrayList<>();

    @Column(name = "home_port", length = 150)
    private String homePort;

    @Column(name = "size", length = 100)
    private String size;

    @Column(name = "address", length = 500)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private VesselStatus status = VesselStatus.ACTIVE;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
