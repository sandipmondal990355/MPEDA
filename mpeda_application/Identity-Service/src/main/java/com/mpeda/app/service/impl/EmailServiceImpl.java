//package com.mpeda.app.service.impl;
//
//import com.mpeda.app.service.interfaces.EmailService;
//import jakarta.mail.MessagingException;
//import jakarta.mail.internet.MimeMessage;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.mail.javamail.MimeMessageHelper;
//import org.springframework.scheduling.annotation.Async;
//import org.springframework.stereotype.Service;
//import org.thymeleaf.context.Context;
//import org.thymeleaf.spring6.SpringTemplateEngine;
//
//import java.io.UnsupportedEncodingException;
//import java.nio.charset.StandardCharsets;
//
//@Service
//@RequiredArgsConstructor
//@Slf4j
//public class EmailServiceImpl implements EmailService {
//
//    private static final String SENDER_NAME = "MPEDA Portal Support";
//    private static final String OTP_TEMPLATE = "email/otp-email";
//    private static final String RESET_SUCCESS_TEMPLATE = "email/password-reset-success";
//
//    private final JavaMailSender mailSender;
//    private final SpringTemplateEngine templateEngine;
//
//    @Value("${spring.mail.username}")
//    private String fromEmail;
//
//    @Override
//    @Async
//    public void sendOtpEmail(String toEmail, String otp, int expirationMinutes) {
//        if (toEmail == null || toEmail.isBlank()) {
//            log.error("Cannot send OTP email: recipient email is null or blank");
//            return;
//        }
//
//        String maskedEmail = maskEmail(toEmail);
//        log.info("Sending password reset OTP email to: {}", maskedEmail);
//
//        try {
//            MimeMessage message = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(
//                    message,
//                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
//                    StandardCharsets.UTF_8.name()
//            );
//
//            helper.setFrom(fromEmail, SENDER_NAME);
//            helper.setTo(toEmail.trim());
//            helper.setSubject("MPEDA Portal - Password Reset OTP");
//
//            Context context = new Context();
//            context.setVariable("otp", otp);
//            context.setVariable("expirationMinutes", expirationMinutes);
//
//            String htmlContent = templateEngine.process(OTP_TEMPLATE, context);
//            helper.setText(htmlContent, true);
//
//            mailSender.send(message);
//            log.info("Password reset OTP email sent successfully to: {}", maskedEmail);
//
//        } catch (MessagingException | UnsupportedEncodingException e) {
//            log.error("Failed to compose or send OTP email to {}: {}", maskedEmail, e.getMessage());
//            throw new IllegalStateException("Failed to send OTP email. Please try again later.", e);
//        } catch (Exception e) {
//            log.error("Unexpected error while sending OTP email to {}: {}", maskedEmail, e.getMessage());
//            throw new IllegalStateException("Failed to send OTP email: " + e.getMessage(), e);
//        }
//    }
//
//    @Override
//    @Async
//    public void sendPasswordResetSuccessEmail(String toEmail, String fullName) {
//        if (toEmail == null || toEmail.isBlank()) {
//            log.warn("Cannot send password reset confirmation: recipient email is null or blank");
//            return;
//        }
//
//        String maskedEmail = maskEmail(toEmail);
//        log.info("Sending password reset confirmation notification to: {}", maskedEmail);
//
//        try {
//            MimeMessage message = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(
//                    message,
//                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
//                    StandardCharsets.UTF_8.name()
//            );
//
//            helper.setFrom(fromEmail, SENDER_NAME);
//            helper.setTo(toEmail.trim());
//            helper.setSubject("MPEDA Portal - Password Changed Successfully");
//
//            String displayName = (fullName != null && !fullName.isBlank()) ? fullName : "Stakeholder";
//            Context context = new Context();
//            context.setVariable("displayName", displayName);
//
//            String htmlContent = templateEngine.process(RESET_SUCCESS_TEMPLATE, context);
//            helper.setText(htmlContent, true);
//
//            mailSender.send(message);
//            log.info("Password reset confirmation email sent successfully to: {}", maskedEmail);
//
//        } catch (Exception e) {
//            log.warn("Could not send password reset confirmation email to {}: {}", maskedEmail, e.getMessage());
//            // Do not rethrow since password has already been reset successfully
//        }
//    }
//
//    @Override
//    @Async
//    public void sendWelcomeUserEmail(String toEmail, String fullName, String userId, String temporaryPassword) {
//        if (toEmail == null || toEmail.isBlank()) {
//            log.warn("Cannot send welcome email: recipient email is null or blank");
//            return;
//        }
//
//        String maskedEmail = maskEmail(toEmail);
//        log.info("Sending welcome credentials email to: {}", maskedEmail);
//
//        try {
//            MimeMessage message = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(
//                    message,
//                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
//                    StandardCharsets.UTF_8.name()
//            );
//
//            helper.setFrom(fromEmail, SENDER_NAME);
//            helper.setTo(toEmail.trim());
//            helper.setSubject("Welcome to MPEDA Portal - Your Account Details");
//
//            String displayName = (fullName != null && !fullName.isBlank()) ? fullName : "User";
//            String emailBody = String.format(
//                    "<html><body>" +
//                    "<h2>Welcome to MPEDA Portal, %s!</h2>" +
//                    "<p>Your account has been created by the Administrator. Here are your login credentials:</p>" +
//                    "<ul>" +
//                    "<li><b>User ID:</b> %s</li>" +
//                    "<li><b>Email:</b> %s</li>" +
//                    "<li><b>Temporary Password:</b> %s</li>" +
//                    "</ul>" +
//                    "<p>Please log in to the MPEDA Web Portal using your email and temporary password, and change your password immediately.</p>" +
//                    "<br><p>Best regards,<br>MPEDA Portal Team</p>" +
//                    "</body></html>",
//                    displayName, userId, toEmail, temporaryPassword
//            );
//
//            helper.setText(emailBody, true);
//            mailSender.send(message);
//            log.info("Welcome email sent successfully to: {}", maskedEmail);
//
//        } catch (Exception e) {
//            log.warn("Could not send welcome email to {}: {}", maskedEmail, e.getMessage());
//        }
//    }
//
//    private String maskEmail(String email) {
//        int atIndex = email.indexOf('@');
//        if (atIndex <= 1) {
//            return "***" + email.substring(Math.max(0, atIndex));
//        }
//        String namePart = email.substring(0, atIndex);
//        String domainPart = email.substring(atIndex);
//        String maskedName = namePart.charAt(0) + "***" + namePart.charAt(namePart.length() - 1);
//        return maskedName + domainPart;
//    }
//}

package com.mpeda.app.service.impl;

import com.mpeda.app.service.interfaces.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl implements EmailService {

    private static final String SENDER_NAME = "MPEDA Portal Support";
    private static final String OTP_TEMPLATE = "email/otp-email";
    private static final String RESET_SUCCESS_TEMPLATE = "email/password-reset-success";

    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Override
    @Async
    public void sendOtpEmail(String toEmail, String otp, int expirationMinutes) {
        if (toEmail == null || toEmail.isBlank()) {
            log.error("Cannot send OTP email: recipient email is null or blank");
            return;
        }

        String maskedEmail = maskEmail(toEmail);
        log.info("Sending OTP email to: {}", maskedEmail);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );

            helper.setFrom(fromEmail, SENDER_NAME);
            helper.setTo(toEmail.trim());
            helper.setSubject("MPEDA Portal - Email Verification OTP");

            Context context = new Context();
            context.setVariable("otp", otp);
            context.setVariable("expirationMinutes", expirationMinutes);

            String htmlContent = templateEngine.process(OTP_TEMPLATE, context);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            log.info("OTP email sent successfully to: {}", maskedEmail);

        } catch (MessagingException | UnsupportedEncodingException e) {
            log.error("Failed to compose or send OTP email to {}: {}", maskedEmail, e.getMessage());
            throw new IllegalStateException("Failed to send OTP email. Please try again later.", e);
        } catch (Exception e) {
            log.error("Unexpected error while sending OTP email to {}: {}", maskedEmail, e.getMessage());
            throw new IllegalStateException("Failed to send OTP email: " + e.getMessage(), e);
        }
    }

    @Override
    @Async
    public void sendPasswordResetSuccessEmail(String toEmail, String fullName) {
        if (toEmail == null || toEmail.isBlank()) {
            log.warn("Cannot send password reset confirmation: recipient email is null or blank");
            return;
        }

        String maskedEmail = maskEmail(toEmail);
        log.info("Sending password reset confirmation notification to: {}", maskedEmail);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );

            helper.setFrom(fromEmail, SENDER_NAME);
            helper.setTo(toEmail.trim());
            helper.setSubject("MPEDA Portal - Password Changed Successfully");

            String displayName = (fullName != null && !fullName.isBlank()) ? fullName : "Stakeholder";
            Context context = new Context();
            context.setVariable("displayName", displayName);

            String htmlContent = templateEngine.process(RESET_SUCCESS_TEMPLATE, context);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            log.info("Password reset confirmation email sent successfully to: {}", maskedEmail);

        } catch (Exception e) {
            log.warn("Could not send password reset confirmation email to {}: {}", maskedEmail, e.getMessage());
            // Do not rethrow since password has already been reset successfully
        }
    }

    @Override
    @Async
    public void sendWelcomeUserEmail(String toEmail, String fullName, String userId, String temporaryPassword) {
        if (toEmail == null || toEmail.isBlank()) {
            log.warn("Cannot send welcome email: recipient email is null or blank");
            return;
        }

        String maskedEmail = maskEmail(toEmail);
        log.info("Sending welcome credentials email to: {}", maskedEmail);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );

            helper.setFrom(fromEmail, SENDER_NAME);
            helper.setTo(toEmail.trim());
            helper.setSubject("Welcome to MPEDA Portal - Your Account Details");

            String displayName = (fullName != null && !fullName.isBlank()) ? fullName : "User";
            String emailBody = String.format(
                    "<html><body>" +
                            "<h2>Welcome to MPEDA Portal, %s!</h2>" +
                            "<p>Your account has been created by the Administrator. Here are your login credentials:</p>" +
                            "<ul>" +
                            "<li><b>User ID:</b> %s</li>" +
                            "<li><b>Email:</b> %s</li>" +
                            "<li><b>Temporary Password:</b> %s</li>" +
                            "</ul>" +
                            "<p>Please log in to the MPEDA Web Portal using your email and temporary password, and change your password immediately.</p>" +
                            "<br><p>Best regards,<br>MPEDA Portal Team</p>" +
                            "</body></html>",
                    displayName, userId, toEmail, temporaryPassword
            );

            helper.setText(emailBody, true);
            mailSender.send(message);
            log.info("Welcome email sent successfully to: {}", maskedEmail);

        } catch (Exception e) {
            log.warn("Could not send welcome email to {}: {}", maskedEmail, e.getMessage());
        }
    }

    private String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) {
            return "***" + email.substring(Math.max(0, atIndex));
        }
        String namePart = email.substring(0, atIndex);
        String domainPart = email.substring(atIndex);
        String maskedName = namePart.charAt(0) + "***" + namePart.charAt(namePart.length() - 1);
        return maskedName + domainPart;
    }
}
