package com.mpeda.app.repository;

import com.mpeda.app.entity.Document;
import com.mpeda.app.enums.DocumentStatus;
import com.mpeda.app.enums.ResourceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DocumentRepository extends JpaRepository<Document, UUID> {

    Optional<Document> findByIdAndStatus(UUID id, DocumentStatus status);

    List<Document> findByResourceTypeAndResourceIdAndStatus(ResourceType resourceType, String resourceId, DocumentStatus status);

    List<Document> findByResourceTypeAndResourceId(ResourceType resourceType, String resourceId);

    Optional<Document> findByResourceTypeAndResourceIdAndDocumentCategoryAndStatus(
            ResourceType resourceType, String resourceId, String documentCategory, DocumentStatus status);

    List<Document> findByUploadedByAndStatus(String uploadedBy, DocumentStatus status);

    boolean existsByFileChecksumAndStatus(String fileChecksum, DocumentStatus status);

    List<Document> findByResourceIdAndStatus(String resourceId, DocumentStatus status);
}
