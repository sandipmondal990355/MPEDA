package com.mpeda.app.service.interfaces;

import com.mpeda.app.dto.request.UserVerificationRequestDto;
import com.mpeda.app.dto.response.UserResponseDto;
import com.mpeda.app.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserManagementService {

    Page<UserResponseDto> getPendingUsers(Pageable pageable);

    Page<UserResponseDto> getUsersByStatus(UserStatus status, Pageable pageable);

    UserResponseDto getUserDetails(UUID id);

    UserResponseDto verifyUser(UUID id, UserVerificationRequestDto requestDto);
}
