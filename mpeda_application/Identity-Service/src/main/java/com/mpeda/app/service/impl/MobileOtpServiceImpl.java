package com.mpeda.app.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.config.MobileNumberUtil;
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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service("msg91DirectOtpService")
@RequiredArgsConstructor
public class MobileOtpServiceImpl implements MobileOtpService {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final SessionVerificationTokenRepository sessionTokenRepository;

    @Value("${msg91.authkey}")
    private String authKey;

    @Value("${msg91.templateId}")
    private String templateId;

    @Value("${msg91.otp.expiry}")
    private String otpExpiry;

    @Value("${msg91.url.send}")
    private String sendUrl;

    @Value("${msg91.url.verify}")
    private String verifyUrl;

    @Value("${msg91.url.retry}")
    private String retryUrl;

    @Override
    public String sendOtp(OtpRequest request) {
        String formattedMobile = MobileNumberUtil.ensure91Prefix(request.getMobile());

        log.info("Sending direct MSG91 OTP to mobile: [PROTECTED]");

        HttpResponse<String> response = Unirest.post(sendUrl)
                .header("Content-Type", "application/json")
                .queryString("otp_expiry", otpExpiry)
                .queryString("template_id", templateId)
                .queryString("mobile", formattedMobile)
                .queryString("authkey", authKey)
                .queryString("realTimeResponse", "1")
                .body("{\"Param1\": \"User\", \"Param2\": \"OTP\", \"Param3\": \"CMS Portal\"}")
                .asString();

        log.info("MSG91 Send OTP Status: {}", response.getStatus());

        return response.getBody();
    }

    @Override
    @Transactional
    public OtpVerifyResponseDto verifyOtp(OTPVerifyRequest request) {
        String formattedMobile = MobileNumberUtil.ensure91Prefix(request.getMobile());

        log.info("Verifying direct MSG91 OTP for mobile: [PROTECTED]");

        HttpResponse<String> response = Unirest.get(verifyUrl)
                .queryString("mobile", formattedMobile)
                .queryString("otp", request.getOtp())
                .queryString("authkey", authKey)
                .asString();

        log.info("MSG91 Verify OTP Status: {}", response.getStatus());
        String responseBody = response.getBody();

        try {
            JsonNode rootNode = objectMapper.readTree(responseBody);
            String message = rootNode.has("message") ? rootNode.get("message").asText() : "Unknown response";
            String type = rootNode.has("type") ? rootNode.get("type").asText() : "unknown";

            if ("success".equalsIgnoreCase(type)) {
                String plainMobile = request.getMobile().trim();
                sessionTokenRepository.expirePreviousTokensForMobile(plainMobile, TokenStatus.EXPIRED, TokenStatus.VERIFIED);

                String sessionVerificationToken = UUID.randomUUID().toString();
                LocalDateTime now = LocalDateTime.now();

                SessionVerificationToken token = SessionVerificationToken.builder()
                        .sessionVerificationToken(sessionVerificationToken)
                        .mobileNumber(plainMobile)
                        .status(TokenStatus.VERIFIED)
                        .verifiedAt(now)
                        .expiresAt(now.plusMinutes(30))
                        .build();

                sessionTokenRepository.save(token);

                return OtpVerifyResponseDto.builder()
                        .sessionVerificationToken(sessionVerificationToken)
                        .mobileNumber(plainMobile)
                        .expiresInMinutes(30)
                        .build();
            } else if ("error".equalsIgnoreCase(type)) {
                if ("OTP expired".equalsIgnoreCase(message)) {
                    throw new IllegalArgumentException("OTP has expired. Please request a new OTP.");
                } else if ("Invalid OTP".equalsIgnoreCase(message)) {
                    throw new IllegalArgumentException("Invalid OTP. Please enter the correct code.");
                } else if ("Mobile no. already verified".equalsIgnoreCase(message)) {
                    throw new IllegalArgumentException("Mobile number is already verified.");
                }
                throw new IllegalArgumentException("OTP verification failed: " + message);
            }
            throw new IllegalArgumentException("Unknown OTP service response");
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error parsing MSG91 verify OTP response: {}", responseBody, e);
            throw new IllegalArgumentException("Failed to verify OTP. Please try again.");
        }
    }

    @Override
    public String resendOtp(String mobile) {
        String formattedMobile = MobileNumberUtil.ensure91Prefix(mobile);

        log.info("Resending direct MSG91 OTP to mobile: [PROTECTED]");

        HttpResponse<String> response = Unirest.get(retryUrl)
                .queryString("mobile", formattedMobile)
                .queryString("authkey", authKey)
                .queryString("retrytype", "text")
                .asString();

        log.info("MSG91 Resend OTP Status: {}", response.getStatus());

        return response.getBody();
    }
}
