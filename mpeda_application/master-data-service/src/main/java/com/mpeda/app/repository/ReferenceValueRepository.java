package com.mpeda.app.repository;

import com.mpeda.app.entity.ReferenceValueEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ReferenceValueRepository extends JpaRepository<ReferenceValueEntity, UUID>, JpaSpecificationExecutor<ReferenceValueEntity> {
    List<ReferenceValueEntity> findByTypeAndActiveTrueOrderBySortOrderAsc(String type);
    List<ReferenceValueEntity> findByTypeOrderBySortOrderAsc(String type);
    List<ReferenceValueEntity> findByActiveTrueOrderBySortOrderAsc();
}
