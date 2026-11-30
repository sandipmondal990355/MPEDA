package com.mpeda.app.repository;

import com.mpeda.app.entity.HaulEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface HaulRepository extends JpaRepository<HaulEntity, UUID>, JpaSpecificationExecutor<HaulEntity> {
}
