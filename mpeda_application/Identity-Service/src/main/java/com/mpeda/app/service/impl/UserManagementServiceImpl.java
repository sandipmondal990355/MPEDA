package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.UserVerificationRequestDto;
import com.mpeda.app.dto.response.UserResponseDto;
import com.mpeda.app.entity.User;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.mapper.UserMapper;
import com.mpeda.app.repository.UserRepository;
import com.mpeda.app.service.interfaces.UserManagementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserManagementServiceImpl implements UserManagementService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final HarbourLookupService harbourLookupService;

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponseDto> getPendingUsers(Pageable pageable) {
        log.info("Fetching pending users page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());
        return HarbourLookupService.enrichPage(
                userRepository.findByStatus(UserStatus.PENDING, pageable)
                        .map(userMapper::toResponseDto),
                harbourLookupService);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponseDto> getUsersByStatus(UserStatus status, Pageable pageable) {
        log.info("Fetching users with status: {}, page: {}, size: {}", status, pageable.getPageNumber(), pageable.getPageSize());
        return HarbourLookupService.enrichPage(
                userRepository.findByStatus(status, pageable)
                        .map(userMapper::toResponseDto),
                harbourLookupService);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto getUserDetails(UUID id) {
        log.info("Fetching user details for ID: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
        return HarbourLookupService.enrich(userMapper.toResponseDto(user), harbourLookupService);
    }

    @Override
    @Transactional
    public UserResponseDto verifyUser(UUID id, UserVerificationRequestDto requestDto) {
        log.info("Verifying user ID: {} with new status: {}", id, requestDto.status());

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));

        UserStatus newStatus = requestDto.status();
        if (newStatus != UserStatus.ACTIVE && newStatus != UserStatus.REJECTED) {
            throw new IllegalArgumentException("Invalid status update. Only ACTIVE (approve) or REJECTED (reject) are allowed.");
        }

        if (newStatus == UserStatus.REJECTED && (requestDto.comment() == null || requestDto.comment().isBlank())) {
            throw new IllegalArgumentException("Rejection reason/comment is mandatory when status is REJECTED.");
        }

        user.setStatus(newStatus);
        user.setRegistrationStatus(newStatus == UserStatus.ACTIVE ? "APPROVED" : "REJECTED");

        if (requestDto.comment() != null && !requestDto.comment().isBlank()) {
            user.setRegistrationComment(requestDto.comment().trim());
        }

        User savedUser = userRepository.save(user);
        log.info("User ID: {} ({}) successfully updated to status: {}", savedUser.getId(), savedUser.getUserId(), savedUser.getStatus());

        return HarbourLookupService.enrich(userMapper.toResponseDto(savedUser), harbourLookupService);
    }
}
