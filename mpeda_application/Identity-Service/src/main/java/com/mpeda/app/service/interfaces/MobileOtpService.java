package com.mpeda.app.service.interfaces;

import com.mpeda.app.dto.request.OTPVerifyRequest;
import com.mpeda.app.dto.request.OtpRequest;
import com.mpeda.app.dto.response.OtpVerifyResponseDto;

public interface MobileOtpService {
    String sendOtp(OtpRequest request);
    OtpVerifyResponseDto verifyOtp(OTPVerifyRequest request);
    String resendOtp(String mobile);
}
