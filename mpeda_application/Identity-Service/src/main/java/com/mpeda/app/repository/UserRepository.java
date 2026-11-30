package com.mpeda.app.repository;

import com.mpeda.app.entity.User;
import com.mpeda.app.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByUserId(String userId);

    List<User> findByUserIdInOrderByCreatedAtDesc(Collection<String> userIds);

    Optional<User> findByEmail(String email);

    Optional<User> findByMobileNumber(String mobileNumber);

    Optional<User> findByRegistrationNumber(String registrationNumber);

    Optional<User> findByUserIdOrEmailOrMobileNumber(String userId, String email, String mobileNumber);

    boolean existsByUserId(String userId);

    boolean existsByEmail(String email);

    boolean existsByMobileNumber(String mobileNumber);

    boolean existsByRegistrationNumber(String registrationNumber);

    List<User> findByUserRoles_Role_Name(String roleName);

    List<User> findByStatus(UserStatus status);

    Page<User> findByStatus(UserStatus status, Pageable pageable);

    @Query("""
        SELECT DISTINCT u FROM User u
        LEFT JOIN u.userRoles ur
        LEFT JOIN ur.role r
        WHERE (:roleName IS NULL OR r.name = :roleName)
          AND (:status IS NULL OR u.status = :status)
          AND (
              :search IS NULL OR :search = '' OR (
                  LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%')) OR
                  LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%')) OR
                  LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) OR
                  LOWER(u.userId) LIKE LOWER(CONCAT('%', :search, '%')) OR
                  u.mobileNumber LIKE CONCAT('%', :search, '%')
              )
          )
    """)
    Page<User> findUsersWithFilters(
            @Param("roleName") String roleName,
            @Param("status") UserStatus status,
            @Param("search") String search,
            Pageable pageable
    );

    @Query("""
        SELECT DISTINCT u FROM User u
        JOIN u.userRoles ur
        JOIN ur.role r
        WHERE (r.name IN :roleNames)
          AND (:status IS NULL OR u.status = :status)
          AND (
              :search IS NULL OR :search = '' OR (
                  LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%')) OR
                  LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%')) OR
                  LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) OR
                  LOWER(u.userId) LIKE LOWER(CONCAT('%', :search, '%')) OR
                  u.mobileNumber LIKE CONCAT('%', :search, '%')
              )
          )
    """)
    Page<User> findWebUsersWithFilters(
            @Param("roleNames") Collection<String> roleNames,
            @Param("status") UserStatus status,
            @Param("search") String search,
            Pageable pageable
    );
}
