package com.mpeda.app.mapper;

import com.mpeda.app.dto.request.RegisterRequestDto;
import com.mpeda.app.dto.response.UserResponseDto;
import com.mpeda.app.entity.Language;
import com.mpeda.app.entity.User;
import com.mpeda.app.entity.UserRole;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "language", ignore = true)
    @Mapping(target = "userRoles", ignore = true)
    @Mapping(target = "registrationStatus", ignore = true)
    @Mapping(target = "registrationComment", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "mpin", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "emailVerified", ignore = true)
    @Mapping(target = "mobileVerified", ignore = true)
    @Mapping(target = "address", ignore = true)
    @Mapping(target = "organizationDetails", ignore = true)
    User toEntity(RegisterRequestDto requestDto);

    @Mapping(target = "roles", source = "userRoles", qualifiedByName = "mapUserRolesToRoleNames")
    @Mapping(target = "language", source = "language", qualifiedByName = "mapLanguageToCode")
    @Mapping(target = "homePortDetails", ignore = true)
    UserResponseDto toResponseDto(User user);

    @Named("mapUserRolesToRoleNames")
    default Set<String> mapUserRolesToRoleNames(Set<UserRole> userRoles) {
        if (userRoles == null || userRoles.isEmpty()) {
            return Collections.emptySet();
        }
        return userRoles.stream()
                .filter(UserRole::getIsActive)
                .map(ur -> ur.getRole().getName())
                .collect(Collectors.toSet());
    }

    @Named("mapLanguageToCode")
    default String mapLanguageToCode(Language language) {
        return language != null ? language.getCode() : null;
    }
}