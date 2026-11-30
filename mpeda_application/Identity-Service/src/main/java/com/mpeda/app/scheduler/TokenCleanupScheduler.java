package com.mpeda.app.scheduler;

import com.mpeda.app.enums.TokenStatus;
import com.mpeda.app.repository.EmailOtpRepository;
import com.mpeda.app.repository.SessionVerificationTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class TokenCleanupScheduler {

    private final SessionVerificationTokenRepository sessionTokenRepository;
    private final EmailOtpRepository emailOtpRepository;

    /**
     * Scheduled cleanup job that runs once daily at midnight (12:00 AM IST).
     * Deletes:
     * 1. Session verification tokens where expiresAt < now (expired by time),
     *    or status = CONSUMED (already used), or status = EXPIRED.
     * 2. Email OTPs that have expired or been used.
     */
    @Scheduled(cron = "0 0 0 * * ?", zone = "Asia/Kolkata")
    @Transactional
    public void cleanupExpiredTokens() {
        LocalDateTime now = LocalDateTime.now();
        log.info("Starting scheduled midnight cleanup of expired and consumed tokens at {}", now);

        try {
            int deletedSessionTokens = sessionTokenRepository.deleteExpiredOrConsumedTokens(
                    now,
                    TokenStatus.CONSUMED,
                    TokenStatus.EXPIRED
            );
            log.info("Cleaned up {} expired / consumed session verification tokens from database", deletedSessionTokens);

            emailOtpRepository.deleteExpiredOrUsedOtps(now);
            log.info("Cleaned up expired / used email OTPs from database");

            log.info("Scheduled token cleanup completed successfully at {}", LocalDateTime.now());
        } catch (Exception ex) {
            log.error("Error during scheduled token cleanup: {}", ex.getMessage(), ex);
        }
    }
}
