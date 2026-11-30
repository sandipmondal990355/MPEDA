package com.mpeda.app.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.config.SecurityConfig;
import com.mpeda.app.dto.request.WebLoginRequestDto;
import com.mpeda.app.dto.response.WebLoginResponseDto;
import com.mpeda.app.dto.response.WebUserResponseDto;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.exception.FirstTimeLoginException;
import com.mpeda.app.exception.GlobalExceptionHandler;
import com.mpeda.app.repository.UserRepository;
import com.mpeda.app.security.JwtAuthenticationFilter;
import com.mpeda.app.security.JwtService;
import com.mpeda.app.service.interfaces.WebUserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WebAuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class WebAuthControllerFirstTimeLoginTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WebUserService webUserService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @DisplayName("Web Login throws FirstTimeLoginException on unverified mobile returning HTTP 202 with flags (same as Captain flow)")
    void login_firstTimeLogin_returnsAcceptedWithFlags() throws Exception {
        WebLoginRequestDto request = new WebLoginRequestDto("akshay@mpeda.gov.in", "TempPass123");

        when(webUserService.login(any(WebLoginRequestDto.class)))
                .thenThrow(new FirstTimeLoginException("Mobile number is not verified. An OTP has been sent to your registered mobile number to verify and reset your default password.", true));

        mockMvc.perform(post("/api/v1/web/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value(202))
                .andExpect(jsonPath("$.firstTimeLogin").value(true))
                .andExpect(jsonPath("$.requiresPasswordReset").value(true))
                .andExpect(jsonPath("$.message").value("Mobile number is not verified. An OTP has been sent to your registered mobile number to verify and reset your default password."));
    }

    @Test
    @DisplayName("Web Login succeeds normally after mobile is verified and password has been set, returning HTTP 200 with tokens")
    void login_subsequentLogin_returnsOkWithTokens() throws Exception {
        WebLoginRequestDto request = new WebLoginRequestDto("akshay@mpeda.gov.in", "Permanent@123");

        WebUserResponseDto userDto = new WebUserResponseDto(
                UUID.randomUUID(),
                "MPEDA-WEB-OF-2026-00001",
                "Akshay",
                null,
                "Kumar",
                "Akshay Kumar",
                "akshay@mpeda.gov.in",
                true,
                "9876543210",
                true,
                Set.of("MPEDA_OFFICER"),
                "Kochi",
                "MPEDA",
                UserStatus.ACTIVE,
                "en",
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        WebLoginResponseDto responseDto = new WebLoginResponseDto(
                "mockAccessToken",
                "mockRefreshToken",
                "Bearer",
                28800L,
                true,
                userDto
        );

        when(webUserService.login(any(WebLoginRequestDto.class))).thenReturn(responseDto);

        mockMvc.perform(post("/api/v1/web/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("mockAccessToken"))
                .andExpect(jsonPath("$.data.isWebLogin").value(true))
                .andExpect(jsonPath("$.data.user.roles[0]").value("MPEDA_OFFICER"));
    }
}
