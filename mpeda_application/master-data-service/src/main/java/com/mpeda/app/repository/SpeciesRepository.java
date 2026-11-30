package com.mpeda.app.repository;

import com.mpeda.app.entity.SpeciesEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SpeciesRepository extends JpaRepository<SpeciesEntity, UUID>, JpaSpecificationExecutor<SpeciesEntity> {
    Optional<SpeciesEntity> findByFaocode(String faocode);
    boolean existsByFaocode(String faocode);
    boolean existsByFaocodeAndIdNot(String faocode, UUID id);
}
