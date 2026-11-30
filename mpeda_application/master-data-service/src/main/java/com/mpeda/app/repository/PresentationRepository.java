package com.mpeda.app.repository;

import com.mpeda.app.entity.PresentationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PresentationRepository extends JpaRepository<PresentationEntity, UUID>, JpaSpecificationExecutor<PresentationEntity> {

    boolean existsByPresentationNameIgnoreCase(String presentationName);

    boolean existsByPresentationNameIgnoreCaseAndIdNot(String presentationName, UUID id);

    @Query(value = "SELECT nextval('presentation_no_seq')", nativeQuery = true)
    long nextPresentationSeq();
}