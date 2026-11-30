package com.mpeda.app.service.interfaces;

import com.mpeda.app.dto.request.ChangePasswordRequestDto;
import com.mpeda.app.dto.request.CreateUserRequestDto;
import com.mpeda.app.dto.request.ForgotPasswordRequestDto;
import com.mpeda.app.dto.request.RefreshTokenRequestDto;
import com.mpeda.app.dto.request.ResetPasswordRequestDto;
import com.mpeda.app.dto.request.UpdateWebUserAdminRequestDto;
import com.mpeda.app.dto.request.UpdateWebUserProfileRequestDto;
import com.mpeda.app.dto.request.UpdateWebUserStatusRequestDto;
import com.mpeda.app.dto.request.WebLoginRequestDto;
import com.mpeda.app.dto.response.WebLoginResponseDto;
import com.mpeda.app.dto.response.WebUserResponseDto;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.enums.WebRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface WebUserService {

    WebLoginResponseDto login(WebLoginRequestDto requestDto);

    WebLoginResponseDto refreshToken(RefreshTokenRequestDto requestDto);

    WebUserResponseDto createWebUser(CreateUserRequestDto requestDto);

    WebUserResponseDto getWebUserProfile(String userIdentifier);

    WebUserResponseDto updateMyProfile(String userIdentifier, UpdateWebUserProfileRequestDto requestDto);

    Page<WebUserResponseDto> getWebUsers(WebRole role, UserStatus status, String search, Pageable pageable);

    WebUserResponseDto getWebUserById(UUID id);

    WebUserResponseDto updateWebUserByAdmin(UUID id, UpdateWebUserAdminRequestDto requestDto);

    WebUserResponseDto updateWebUserStatus(UUID id, UpdateWebUserStatusRequestDto requestDto);

    void forgotPassword(ForgotPasswordRequestDto requestDto);

    void resetPassword(ResetPasswordRequestDto requestDto);

    void changePassword(String userIdentifier, ChangePasswordRequestDto requestDto);
}

