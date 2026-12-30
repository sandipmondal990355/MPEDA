package com.mpeda.app.repository;

import com.mpeda.app.entity.LogisticLotStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LogisticLotStatusRepository extends JpaRepository<LogisticLotStatus, UUID> {

    Optional<LogisticLotStatus> findByLotId(String lotId);

    List<LogisticLotStatus> findByLotIdIn(Collection<String> lotIds);

    List<LogisticLotStatus> findByLogisticIdAndLotIdIn(UUID logisticId, Collection<String> lotIds);

    List<LogisticLotStatus> findByLogisticId(UUID logisticId);
}
