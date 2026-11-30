package com.mpeda.app.repository;

import com.mpeda.app.entity.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, UUID> {

    List<RolePermission> findByRole_Name(String roleName);

    List<RolePermission> findByPermission_Name(String permissionName);

    boolean existsByRole_NameAndPermission_Name(String roleName, String permissionName);
}
