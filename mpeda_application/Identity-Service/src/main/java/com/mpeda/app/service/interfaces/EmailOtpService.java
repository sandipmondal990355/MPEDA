//package com.mpeda.app.service.interfaces;
//
//import com.mpeda.app.dto.request.EmailOtpRequestDto;
//
//public interface EmailOtpService {
//    void sendEmailOtp(EmailOtpRequestDto request);
//}

package com.mpeda.app.service.interfaces;

import com.mpeda.app.dto.request.EmailOtpRequestDto;
import com.mpeda.app.dto.request.EmailOtpVerifyRequestDto;
import com.mpeda.app.dto.response.OtpVerifyResponseDto;

public interface EmailOtpService {
    void sendEmailOtp(EmailOtpRequestDto request);
    OtpVerifyResponseDto verifyEmailOtp(EmailOtpVerifyRequestDto request);
    void resendEmailOtp(EmailOtpRequestDto request);
}