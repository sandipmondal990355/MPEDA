package com.mpeda.app.repository;

import com.mpeda.app.entity.VesselOwnerCaptain;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VesselOwnerCaptainRepository extends JpaRepository<VesselOwnerCaptain, UUID> {

    List<VesselOwnerCaptain> findByOwnerUserIdAndIsDeletedFalse(String ownerUserId);

    Optional<VesselOwnerCaptain> findByCaptainUserIdAndIsDeletedFalse(String captainUserId);

    Optional<VesselOwnerCaptain> findByOwnerUserIdAndCaptainUserIdAndIsDeletedFalse(String ownerUserId, String captainUserId);

    boolean existsByOwnerUserIdAndCaptainUserIdAndIsDeletedFalse(String ownerUserId, String captainUserId);

    boolean existsByCaptainUserIdAndIsDeletedFalse(String captainUserId);
}

