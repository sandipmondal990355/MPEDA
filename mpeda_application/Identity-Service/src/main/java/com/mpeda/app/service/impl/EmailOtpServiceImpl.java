package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.EmailOtpRequestDto;
import com.mpeda.app.dto.request.EmailOtpVerifyRequestDto;
import com.mpeda.app.dto.response.OtpVerifyResponseDto;
import com.mpeda.app.entity.EmailOtp;
import com.mpeda.app.entity.SessionVerificationToken;
import com.mpeda.app.enums.TokenStatus;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.exception.AccountStatusException;
import com.mpeda.app.repository.EmailOtpRepository;
import com.mpeda.app.repository.SessionVerificationTokenRepository;
import com.mpeda.app.repository.UserRepository;
import com.mpeda.app.service.interfaces.EmailOtpService;
import com.mpeda.app.service.interfaces.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailOtpServiceImpl implements EmailOtpService {

    private static final int SESSION_TOKEN_EXPIRY_MINUTES = 30;

    private final UserRepository userRepository;
    private final EmailOtpRepository emailOtpRepository;
    private final SessionVerificationTokenRepository sessionTokenRepository;
    private final EmailService emailService;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${application.otp.expiration-minutes:5}")
    private int expirationMinutes;

    @Value("${application.otp.max-attempts:3}")
    private int maxAttempts;

    @Value("${application.otp.resend-cooldown-seconds:60}")
    private int resendCooldownSeconds;

    // ------------------------------------------------------------------ SEND
    @Override
    @Transactional
    public void sendEmailOtp(EmailOtpRequestDto request) {
        String email = normalize(request.email());
        log.info("Received email OTP send request for: {}", maskEmail(email));

        rejectIfAccountBlocked(email);
        enforceCooldown(email);
        generateAndDispatchOtp(email);
    }

    // ---------------------------------------------------------------- RESEND
    @Override
    @Transactional
    public void resendEmailOtp(EmailOtpRequestDto request) {
        String email = normalize(request.email());
        log.info("Received email OTP resend request for: {}", maskEmail(email));

        // Same behaviour as mobile retry: only valid if an OTP was requested earlier
        emailOtpRepository.findTopByEmailOrderByCreatedAtDesc(email)
                .orElseThrow(() -> new IllegalArgumentException("No OTP request found for this email. Please request an OTP first."));

        rejectIfAccountBlocked(email);
        enforceCooldown(email);
        generateAndDispatchOtp(email);
    }

    // ---------------------------------------------------------------- VERIFY
    // noRollbackFor: the wrong-attempt counter must be saved even though we throw
    @Override
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public OtpVerifyResponseDto verifyEmailOtp(EmailOtpVerifyRequestDto request) {
        String email = normalize(request.email());
        String submittedOtp = request.otp().trim();
        log.info("Received email OTP verify request for: {}", maskEmail(email));

        EmailOtp emailOtp = emailOtpRepository.findTopByEmailAndIsUsedFalseOrderByCreatedAtDesc(email)
                .orElseThrow(() -> new IllegalArgumentException("No active OTP found for this email. Please request a new OTP."));

        if (emailOtp.getExpiryTime().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("OTP has expired. Please request a new OTP.");
        }

        if (emailOtp.getAttemptCount() >= maxAttempts) {
            throw new IllegalArgumentException("Maximum OTP attempts exceeded. Please request a new OTP.");
        }

        if (!constantTimeEquals(emailOtp.getOtp(), submittedOtp)) {
            emailOtp.setAttemptCount(emailOtp.getAttemptCount() + 1);
            emailOtpRepository.save(emailOtp);
            int remaining = maxAttempts - emailOtp.getAttemptCount();
            if (remaining <= 0) {
                throw new IllegalArgumentException("Invalid OTP. Maximum attempts exceeded. Please request a new OTP.");
            }
            throw new IllegalArgumentException("Invalid OTP. " + remaining + " attempt(s) remaining.");
        }

        // OTP is single-use
        emailOtp.setUsed(true);
        emailOtpRepository.save(emailOtp);

        // Issue session verification token (same as mobile flow) - invalidate older ones first
        sessionTokenRepository.expirePreviousTokensForEmail(email, TokenStatus.EXPIRED, TokenStatus.VERIFIED);

        String sessionVerificationToken = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();

        sessionTokenRepository.save(SessionVerificationToken.builder()
                .sessionVerificationToken(sessionVerificationToken)
                .email(email)
                .status(TokenStatus.VERIFIED)
                .verifiedAt(now)
                .expiresAt(now.plusMinutes(SESSION_TOKEN_EXPIRY_MINUTES))
                .build());

        log.info("Email verified and session verification token issued for: {}", maskEmail(email));

        return OtpVerifyResponseDto.builder()
                .sessionVerificationToken(sessionVerificationToken)
                .email(email)
                .expiresInMinutes(SESSION_TOKEN_EXPIRY_MINUTES)
                .build();
    }

    // --------------------------------------------------------------- HELPERS
    private void generateAndDispatchOtp(String email) {
        // Only one active OTP per email
        emailOtpRepository.deleteByEmail(email);

        // Cryptographically secure 6-digit numeric OTP
        String otp = String.format("%06d", secureRandom.nextInt(1_000_000));

        emailOtpRepository.save(EmailOtp.builder()
                .email(email)
                .otp(otp)
                .expiryTime(LocalDateTime.now().plusMinutes(expirationMinutes))
                .attemptCount(0)
                .isUsed(false)
                .build());

        emailService.sendOtpEmail(email, otp, expirationMinutes);
        log.info("Email OTP generated and dispatched to: {}", maskEmail(email));
    }

    /** If this email already belongs to an account, it must not be blocked/inactive. Unknown emails are allowed (e.g. registration). */
    private void rejectIfAccountBlocked(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            if (user.getStatus() == UserStatus.BLOCKED || user.getStatus() == UserStatus.INACTIVE) {
                throw new AccountStatusException("Your account is currently blocked or inactive. Please contact MPEDA Administrator.");
            }
        });
    }

    /** Stops OTP-email spamming: one OTP email per address per cooldown window. */
    private void enforceCooldown(String email) {
        emailOtpRepository.findTopByEmailOrderByCreatedAtDesc(email).ifPresent(last -> {
            long elapsed = Duration.between(last.getCreatedAt(), LocalDateTime.now()).getSeconds();
            if (elapsed < resendCooldownSeconds) {
                throw new IllegalArgumentException("Please wait " + (resendCooldownSeconds - elapsed) + " seconds before requesting another OTP.");
            }
        });
    }

    private boolean constantTimeEquals(String expected, String actual) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
    }

    private String normalize(String email) {
        return email.trim().toLowerCase();
    }

    private String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) {
            return "***" + email.substring(Math.max(0, atIndex));
        }
        String namePart = email.substring(0, atIndex);
        String domainPart = email.substring(atIndex);
        return namePart.charAt(0) + "***" + namePart.charAt(namePart.length() - 1) + domainPart;
    }
}
