package com.mpeda.app.repository;

import com.mpeda.app.entity.AllocationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AllocationRepository extends JpaRepository<AllocationEntity, UUID> {

    Optional<AllocationEntity> findByIdempotencyKey(String idempotencyKey);

    boolean existsByIdempotencyKey(String idempotencyKey);
}
