package com.mpeda.app.repository;

import com.mpeda.app.entity.CatchLot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CatchLotRepository extends JpaRepository<CatchLot, UUID> {

    List<CatchLot> findByTripIdOrderByCreatedAtDesc(UUID tripId);

    boolean existsByLotNo(String lotNo);
}
