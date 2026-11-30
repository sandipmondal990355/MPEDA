package com.mpeda.app.service.interfaces;

public interface EmailService {

    void sendOtpEmail(String toEmail, String otp, int expirationMinutes);

    void sendPasswordResetSuccessEmail(String toEmail, String fullName);

    void sendWelcomeUserEmail(String toEmail, String fullName, String userId, String temporaryPassword);
}
