package com.mpeda.app.repository;

import com.mpeda.app.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {

    List<UserRole> findByUser_UserId(String userId);

    List<UserRole> findByRole_Name(String roleName);

    boolean existsByUser_UserIdAndRole_Name(String userId, String roleName);
}
