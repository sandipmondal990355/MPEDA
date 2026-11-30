package com.mpeda.app.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.dto.request.OTPVerifyRequest;
import com.mpeda.app.dto.request.OtpRequest;
import com.mpeda.app.dto.response.OtpVerifyResponseDto;
import com.mpeda.app.entity.SessionVerificationToken;
import com.mpeda.app.enums.TokenStatus;
import com.mpeda.app.repository.SessionVerificationTokenRepository;
import com.mpeda.app.service.interfaces.MobileOtpService;
import kong.unirest.HttpResponse;
import kong.unirest.Unirest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.UUID;

@Slf4j
@Service
@Primary
@RequiredArgsConstructor
public class ExternalMobileOtpServiceImpl implements MobileOtpService {

    private static final String EXTERNAL_SEND_URL = "https://mycdl.cms.co.in/api/otp/send";
    private static final String EXTERNAL_VERIFY_URL = "https://mycdl.cms.co.in/api/otp/verify";
    private static final int SESSION_TOKEN_EXPIRY_MINUTES = 30;

    private final SessionVerificationTokenRepository sessionTokenRepository;
    private final ObjectMapper objectMapper;

    private String encodeMobile(String mobile) {
        if (mobile == null || mobile.trim().isEmpty()) {
            throw new IllegalArgumentException("Mobile number cannot be empty");
        }
        String cleanMobile = mobile.trim();
        return Base64.getEncoder().encodeToString(cleanMobile.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String sendOtp(OtpRequest request) {
        String plainMobile = request.getMobile().trim();
        String encodedMobile = encodeMobile(plainMobile);

        log.info("Sending OTP via external bridge for mobile: [PROTECTED]");

        String requestBody = String.format("{\"mobile\":\"%s\",\"fullNameAsAadhar\":\"User\"}", encodedMobile);

        HttpResponse<String> response = Unirest.post(EXTERNAL_SEND_URL)
                .header("Content-Type", "application/json")
                .body(requestBody)
                .asString();

        log.info("External bridge send OTP status: {}", response.getStatus());

        if (response.getStatus() >= 200 && response.getStatus() < 300) {
            return "OTP sent successfully";
        } else {
            log.error("Failed to send OTP via external bridge. Status: {}, Body: {}", response.getStatus(), response.getBody());
            throw new IllegalArgumentException("Failed to send OTP. Please check the mobile number and try again.");
        }
    }

    @Override
    @Transactional
    public OtpVerifyResponseDto verifyOtp(OTPVerifyRequest request) {
        String plainMobile = request.getMobile().trim();
        String encodedMobile = encodeMobile(plainMobile);
        String otp = request.getOtp().trim();

        log.info("Verifying OTP via external bridge for mobile: [PROTECTED]");

        String requestBody = String.format("{\"mobile\":\"%s\",\"otp\":\"%s\"}", encodedMobile, otp);

        HttpResponse<String> response = Unirest.post(EXTERNAL_VERIFY_URL)
                .header("Content-Type", "application/json")
                .body(requestBody)
                .asString();

        log.info("External bridge verify OTP status: {}", response.getStatus());
        String responseBody = response.getBody() != null ? response.getBody() : "";

        boolean isSuccess = false;

        try {
            if (response.getStatus() == 200) {
                if (responseBody.trim().startsWith("{")) {
                    JsonNode root = objectMapper.readTree(responseBody);
                    String type = root.has("type") ? root.get("type").asText() : "";
                    String message = root.has("message") ? root.get("message").asText() : "";

                    if ("success".equalsIgnoreCase(type) || message.toLowerCase().contains("success") || message.toLowerCase().contains("verified")) {
                        isSuccess = true;
                    } else if (message.toLowerCase().contains("expired")) {
                        throw new IllegalArgumentException("OTP has expired. Please request a new OTP.");
                    } else if (message.toLowerCase().contains("invalid")) {
                        throw new IllegalArgumentException("Invalid OTP. Please enter the correct code.");
                    } else if (message.toLowerCase().contains("already verified")) {
                        throw new IllegalArgumentException("Mobile number is already verified.");
                    } else {
                        throw new IllegalArgumentException("OTP verification failed: " + message);
                    }
                } else if (responseBody.toLowerCase().contains("success") || responseBody.toLowerCase().contains("verified")) {
                    isSuccess = true;
                } else if (responseBody.toLowerCase().contains("expired")) {
                    throw new IllegalArgumentException("OTP has expired. Please request a new OTP.");
                } else if (responseBody.toLowerCase().contains("invalid")) {
                    throw new IllegalArgumentException("Invalid OTP. Please enter the correct code.");
                }
            } else {
                if (responseBody.toLowerCase().contains("expired")) {
                    throw new IllegalArgumentException("OTP has expired. Please request a new OTP.");
                } else if (responseBody.toLowerCase().contains("invalid")) {
                    throw new IllegalArgumentException("Invalid OTP. Please enter the correct code.");
                } else {
                    throw new IllegalArgumentException("OTP verification failed. Please try again.");
                }
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error parsing external OTP response: {}", responseBody, e);
            throw new IllegalArgumentException("Failed to verify OTP. Please try again.");
        }

        if (!isSuccess) {
            throw new IllegalArgumentException("Invalid OTP. Please check and try again.");
        }

        // Expire previous active tokens for this mobile number
        sessionTokenRepository.expirePreviousTokensForMobile(plainMobile, TokenStatus.EXPIRED, TokenStatus.VERIFIED);

        // Generate unique session verification token
        String sessionVerificationToken = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();

        SessionVerificationToken token = SessionVerificationToken.builder()
                .sessionVerificationToken(sessionVerificationToken)
                .mobileNumber(plainMobile)
                .status(TokenStatus.VERIFIED)
                .verifiedAt(now)
                .expiresAt(now.plusMinutes(SESSION_TOKEN_EXPIRY_MINUTES))
                .build();

        sessionTokenRepository.save(token);
        log.info("Mobile verified and session verification token generated: {} for mobile: [PROTECTED]", sessionVerificationToken);

        return OtpVerifyResponseDto.builder()
                .sessionVerificationToken(sessionVerificationToken)
                .mobileNumber(plainMobile)
                .expiresInMinutes(SESSION_TOKEN_EXPIRY_MINUTES)
                .build();
    }

    @Override
    public String resendOtp(String mobile) {
        return sendOtp(new OtpRequest(mobile));
    }
}
