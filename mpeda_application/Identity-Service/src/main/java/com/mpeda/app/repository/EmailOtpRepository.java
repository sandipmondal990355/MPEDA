package com.mpeda.app.repository;

import com.mpeda.app.entity.EmailOtp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmailOtpRepository extends JpaRepository<EmailOtp, UUID> {

    Optional<EmailOtp> findTopByEmailAndIsUsedFalseOrderByCreatedAtDesc(String email);

    Optional<EmailOtp> findTopByEmailOrderByCreatedAtDesc(String email);

    @Modifying
    @Query("DELETE FROM EmailOtp p WHERE p.email = :email")
    void deleteByEmail(@Param("email") String email);

    @Modifying
    @Query("DELETE FROM EmailOtp p WHERE p.expiryTime < :cutoffTime OR (p.isUsed = true AND p.createdAt < :cutoffTime)")
    void deleteExpiredOrUsedOtps(@Param("cutoffTime") LocalDateTime cutoffTime);
}
