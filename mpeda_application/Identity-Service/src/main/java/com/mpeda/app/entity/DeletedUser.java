package com.mpeda.app.entity;

import com.mpeda.app.enums.UserStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "deleted_users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"mpin", "language"})
public class DeletedUser {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "first_name", length = 100, nullable = false)
    private String firstName;

    @Column(name = "middle_name", length = 100)
    private String middleName;

    @Column(name = "last_name", length = 100, nullable = false)
    private String lastName;

    @Column(name = "user_id", length = 50, nullable = false)
    private String userId;

    @Column(name = "mobile_number", length = 15)
    private String mobileNumber;

    @Column(name = "mobile_verified", nullable = false)
    private Boolean mobileVerified;

    @Column(name = "email", length = 100)
    private String email;

    @Column(name = "email_verified", nullable = false)
    private Boolean emailVerified;

    @Column(name = "mpin", length = 255)
    private String mpin;

    @Column(name = "registration_number", length = 100)
    private String registrationNumber;

    @Column(name = "address", length = 500)
    private String address;

    @Column(name = "organization_details", length = 255)
    private String organizationDetails;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private UserStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "language_id", nullable = false)
    private Language language;

    @Column(name = "registration_status", length = 50)
    private String registrationStatus;

    @Column(name = "registration_comment", length = 500)
    private String registrationComment;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_by", length = 50, nullable = false)
    private String deletedBy;
}
