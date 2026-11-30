package com.mpeda.app.repository;

import com.mpeda.app.entity.IntegrationEndpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface IntegrationEndpointRepository extends JpaRepository<IntegrationEndpoint, UUID> {

    Optional<IntegrationEndpoint> findByEndpointCodeAndActiveTrue(String endpointCode);

    long countByActiveTrue();

}
