package com.mpeda.app.repository;

import com.mpeda.app.entity.VarianceReason;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface VarianceReasonRepository extends JpaRepository<VarianceReason, UUID> {

    List<VarianceReason> findAllByOrderByReasonAsc();
}
