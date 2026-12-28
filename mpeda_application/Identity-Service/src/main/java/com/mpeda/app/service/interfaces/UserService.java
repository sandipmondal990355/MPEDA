package com.mpeda.app.service.interfaces;

import com.mpeda.app.dto.request.*;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.request.UpdateCaptainRequestDto;
import com.mpeda.app.dto.response.ExporterAgentsResponseDto;
import com.mpeda.app.dto.response.LanguageResponseDto;
import com.mpeda.app.dto.response.LoginResponseDto;
import com.mpeda.app.dto.response.RegisterAgentResponseDto;
import com.mpeda.app.dto.response.RegisterCaptainResponseDto;
import com.mpeda.app.dto.response.RegisterResponseDto;
import com.mpeda.app.dto.response.RoleResponseDto;
import com.mpeda.app.dto.response.UserResponseDto;

import java.util.List;
import java.util.UUID;

public interface UserService {

    ApiResponse<RegisterResponseDto> registerUser(RegisterRequestDto requestDto);

    void setInitialMpin(SetInitialMpinRequestDto requestDto);

    List<LanguageResponseDto> getActiveLanguages();

    LoginResponseDto login(LoginRequestDto loginRequestDto);

    LoginResponseDto refreshToken(RefreshTokenRequestDto refreshTokenRequestDto);

    void resetMpin(ResetMpinRequestDto requestDto);

    UserResponseDto getUserProfile(String userIdentifier);

    UserResponseDto updateUserProfile(String userIdentifier, UpdateUserProfileRequestDto requestDto);

    RegisterCaptainResponseDto registerCaptain(String ownerIdentifier, RegisterCaptainRequestDto requestDto);

    List<RoleResponseDto> getAllMobileRoles();

    List<UserResponseDto> getCaptainsByOwner(String ownerIdentifier);

    UserResponseDto updateCaptain(String ownerIdentifier, UUID captainId, UpdateCaptainRequestDto requestDto);

    void deleteCaptain(String ownerIdentifier, UUID captainId);

    RegisterAgentResponseDto registerAgent(String exporterIdentifier, RegisterAgentRequestDto requestDto);

    List<UserResponseDto> getAllAgents();

    ExporterAgentsResponseDto getAgentsByExporterId(UUID exporterId, String callerIdentifier, boolean isAdmin);

    List<UserResponseDto> getAgentsByExporter(String exporterIdentifier);
}
