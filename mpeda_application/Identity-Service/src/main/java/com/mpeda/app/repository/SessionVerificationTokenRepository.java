package com.mpeda.app.repository;

import com.mpeda.app.entity.SessionVerificationToken;
import com.mpeda.app.enums.TokenStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SessionVerificationTokenRepository extends JpaRepository<SessionVerificationToken, UUID> {

    Optional<SessionVerificationToken> findBySessionVerificationToken(String sessionVerificationToken);

    Optional<SessionVerificationToken> findBySessionVerificationTokenAndStatus(String sessionVerificationToken, TokenStatus status);

    @Modifying
    @Query("UPDATE SessionVerificationToken s SET s.status = :expiredStatus WHERE s.mobileNumber = :mobileNumber AND s.status = :verifiedStatus")
    void expirePreviousTokensForMobile(@Param("mobileNumber") String mobileNumber,
                                       @Param("expiredStatus") TokenStatus expiredStatus,
                                       @Param("verifiedStatus") TokenStatus verifiedStatus);

    @Modifying
    @Query("UPDATE SessionVerificationToken s SET s.status = :expiredStatus WHERE s.email = :email AND s.status = :verifiedStatus")
    void expirePreviousTokensForEmail(@Param("email") String email,
                                      @Param("expiredStatus") TokenStatus expiredStatus,
                                      @Param("verifiedStatus") TokenStatus verifiedStatus);

    @Modifying
    @Query("DELETE FROM SessionVerificationToken s WHERE s.expiresAt < :cutoffTime OR s.status = :consumedStatus OR s.status = :expiredStatus")
    int deleteExpiredOrConsumedTokens(@Param("cutoffTime") LocalDateTime cutoffTime,
                                      @Param("consumedStatus") TokenStatus consumedStatus,
                                      @Param("expiredStatus") TokenStatus expiredStatus);
}
