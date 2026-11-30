package com.mpeda.app.controller;

import com.mpeda.app.dto.request.OTPVerifyRequest;
import com.mpeda.app.dto.request.OtpRequest;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.OtpVerifyResponseDto;
import com.mpeda.app.service.interfaces.MobileOtpService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/auth/mobile-otp")
@RequiredArgsConstructor
@Tag(name = "Mobile OTP Authentication", description = "Endpoints for sending and verifying Mobile SMS OTPs")
public class MobileOtpController {

    private final MobileOtpService mobileOtpService;

    @Operation(summary = "Send Mobile OTP", description = "Dispatches SMS OTP to 10-digit mobile number")
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OTP sent successfully to mobile number"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid mobile number format or gateway failure")
    })
    @PostMapping("/send")
    public ResponseEntity<ApiResponse<Void>> sendOtp(@Valid @RequestBody OtpRequest request) {
        log.info("Received request to send mobile OTP");
        mobileOtpService.sendOtp(request);
        return ResponseEntity.ok(ApiResponse.success("OTP sent successfully"));
    }

    @Operation(summary = "Verify Mobile OTP", description = "Verifies SMS OTP and returns session verification token")
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OTP verified successfully, session token issued"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid or expired OTP code")
    })
    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<OtpVerifyResponseDto>> verifyOtp(@Valid @RequestBody OTPVerifyRequest request) {
        log.info("Received request to verify mobile OTP");
        OtpVerifyResponseDto responseDto = mobileOtpService.verifyOtp(request);
        return ResponseEntity.ok(ApiResponse.success("OTP verified successfully", responseDto));
    }

    @Operation(summary = "Resend Mobile OTP", description = "Resends SMS OTP to 10-digit mobile number")
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OTP resent successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid mobile number or retry limit reached")
    })
    @GetMapping("/resend")
    public ResponseEntity<ApiResponse<Void>> resendOtp(@RequestParam String mobile) {
        log.info("Received request to resend mobile OTP");
        mobileOtpService.resendOtp(mobile);
        return ResponseEntity.ok(ApiResponse.success("OTP resent successfully"));
    }
}
