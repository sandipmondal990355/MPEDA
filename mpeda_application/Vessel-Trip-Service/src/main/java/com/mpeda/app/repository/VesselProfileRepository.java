package com.mpeda.app.repository;

import com.mpeda.app.entity.VesselProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface VesselProfileRepository extends JpaRepository<VesselProfile, UUID> {
}
