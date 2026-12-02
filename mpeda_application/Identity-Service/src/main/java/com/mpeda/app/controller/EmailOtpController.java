//package com.mpeda.app.controller;
//
//import com.mpeda.app.dto.request.EmailOtpRequestDto;
//import com.mpeda.app.dto.response.ApiResponse;
//import com.mpeda.app.service.interfaces.EmailOtpService;
//import io.swagger.v3.oas.annotations.Operation;
//import io.swagger.v3.oas.annotations.responses.ApiResponses;
//import io.swagger.v3.oas.annotations.tags.Tag;
//import jakarta.validation.Valid;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.PostMapping;
//import org.springframework.web.bind.annotation.RequestBody;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RestController;
//
//@RestController
//@RequestMapping("/api/v1/auth/email-otp")
//@RequiredArgsConstructor
//@Slf4j
//@Tag(name = "Email OTP Authentication", description = "Endpoints for Email-based OTP operations")
//public class EmailOtpController {
//
//    private final EmailOtpService emailOtpService;
//
//    @Operation(
//        summary = "Send OTP to Email",
//        description = "Dispatches a secure 6-digit OTP to the provided registered email address. Strictly accepts valid email format only."
//    )
//    @ApiResponses(value = {
//        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OTP sent successfully to registered email"),
//        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "User not found with this email or invalid email format"),
//        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Account is inactive or blocked")
//    })
//    @PostMapping("/send")
//    public ResponseEntity<ApiResponse<Void>> sendEmailOtp(@Valid @RequestBody EmailOtpRequestDto request) {
//        log.info("REST request to send OTP to email");
//        emailOtpService.sendEmailOtp(request);
//        return ResponseEntity.ok(ApiResponse.success("OTP has been sent successfully to your registered email address."));
//    }
//}

package com.mpeda.app.controller;

import com.mpeda.app.dto.request.EmailOtpRequestDto;
import com.mpeda.app.dto.request.EmailOtpVerifyRequestDto;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.OtpVerifyResponseDto;
import com.mpeda.app.service.interfaces.EmailOtpService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/email-otp")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Email OTP Authentication", description = "Endpoints for Email-based OTP operations")
public class EmailOtpController {

    private final EmailOtpService emailOtpService;

    @Operation(
            summary = "Send OTP to Email [Public]",
            description = "**Access:** Public (no authentication required)\n\n" +
                          "Dispatches a secure 6-digit OTP to the provided email address. Strictly accepts valid email format only."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Email address payload to dispatch OTP",
            required = true,
            content = @io.swagger.v3.oas.annotations.media.Content(
                    mediaType = "application/json",
                    schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = EmailOtpRequestDto.class),
                    examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                            name = "Send Email OTP",
                            summary = "Request OTP to email address",
                            value = """
                            {
                              "email": "user@example.com"
                            }
                            """
                    )
            )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OTP sent successfully to email"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid email format or OTP requested too soon (cooldown)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Account is inactive or blocked")
    })
    @PostMapping("/send")
    public ResponseEntity<ApiResponse<Void>> sendEmailOtp(@Valid @RequestBody EmailOtpRequestDto request) {
        log.info("REST request to send OTP to email");
        emailOtpService.sendEmailOtp(request);
        return ResponseEntity.ok(ApiResponse.success("OTP sent successfully"));
    }

    @Operation(
            summary = "Verify Email OTP [Public]",
            description = "**Access:** Public (no authentication required)\n\n" +
                          "Verifies the email OTP and returns a session verification token (valid 30 minutes)."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Email OTP verification payload",
            required = true,
            content = @io.swagger.v3.oas.annotations.media.Content(
                    mediaType = "application/json",
                    schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = EmailOtpVerifyRequestDto.class),
                    examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                            name = "Verify Email OTP",
                            summary = "Verify 6-digit email OTP",
                            value = """
                            {
                              "email": "user@example.com",
                              "otp": "123456"
                            }
                            """
                    )
            )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OTP verified successfully, session token issued"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid / expired OTP or maximum attempts exceeded")
    })
    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<OtpVerifyResponseDto>> verifyEmailOtp(@Valid @RequestBody EmailOtpVerifyRequestDto request) {
        log.info("REST request to verify email OTP");
        OtpVerifyResponseDto responseDto = emailOtpService.verifyEmailOtp(request);
        return ResponseEntity.ok(ApiResponse.success("OTP verified successfully", responseDto));
    }

    @Operation(
            summary = "Resend Email OTP [Public]",
            description = "**Access:** Public (no authentication required)\n\n" +
                          "Generates and sends a fresh OTP to the email. Allowed only after an earlier send and after the cooldown period."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Email address payload to resend OTP",
            required = true,
            content = @io.swagger.v3.oas.annotations.media.Content(
                    mediaType = "application/json",
                    schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = EmailOtpRequestDto.class),
                    examples = @io.swagger.v3.oas.annotations.media.ExampleObject(
                            name = "Resend Email OTP",
                            summary = "Resend OTP to email address",
                            value = """
                            {
                              "email": "user@example.com"
                            }
                            """
                    )
            )
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OTP resent successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "No earlier OTP request, or resend requested before cooldown ended"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Account is inactive or blocked")
    })
    @PostMapping("/resend")
    public ResponseEntity<ApiResponse<Void>> resendEmailOtp(@Valid @RequestBody EmailOtpRequestDto request) {
        log.info("REST request to resend email OTP");
        emailOtpService.resendEmailOtp(request);
        return ResponseEntity.ok(ApiResponse.success("OTP resent successfully"));
    }
}
