package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.DocumentFilterRequestDto;
import com.mpeda.app.dto.request.DocumentItemUploadDto;
import com.mpeda.app.dto.request.DocumentUploadRequestDto;
import com.mpeda.app.dto.response.DocumentResponseDto;
import com.mpeda.app.dto.response.DocumentVersionResponseDto;
import com.mpeda.app.entity.Document;
import com.mpeda.app.entity.DocumentVersion;
import com.mpeda.app.enums.DocumentCategory;
import com.mpeda.app.enums.DocumentStatus;
import com.mpeda.app.enums.ResourceType;
import com.mpeda.app.exception.DocumentNotFoundException;
import com.mpeda.app.exception.FileStorageException;
import com.mpeda.app.exception.InvalidFileException;
import com.mpeda.app.repository.DocumentRepository;
import com.mpeda.app.repository.DocumentVersionRepository;
import com.mpeda.app.security.EncryptionService;
import com.mpeda.app.service.interfaces.DocumentService;
import com.mpeda.app.service.interfaces.S3StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository documentVersionRepository;
    private final S3StorageService s3StorageService;
    private final EncryptionService encryptionService;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Override
    @Transactional
    public DocumentResponseDto uploadDocument(MultipartFile file, DocumentUploadRequestDto requestDto) {
        validateFile(file);
        validateUploadRequest(requestDto);

        String trimmedResourceId = requestDto.getResourceId().trim();
        String originalFileName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "file");
        String objectKey = generateObjectKey(requestDto.getResourceType(), trimmedResourceId, originalFileName);

        log.info("Uploading single document. Resource: {}/{}, Key: {}",
                requestDto.getResourceType(), trimmedResourceId, objectKey);

        PutObjectResponse s3Response = s3StorageService.uploadFile(file, objectKey);

        String encryptedDocNumber = encryptionService.encrypt(requestDto.getDocumentNumber());

        try {
            // 1. Save main Document entry (Version 1)
            Document document = Document.builder()
                    .originalFileName(originalFileName)
                    .s3Bucket(bucketName)
                    .objectKey(objectKey)
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .fileChecksum(s3Response.eTag())
                    .resourceType(requestDto.getResourceType())
                    .resourceId(trimmedResourceId)
                    .documentCategory(requestDto.getDocumentCategory())
                    .documentNumber(encryptedDocNumber)
                    .currentVersion(1)
                    .uploadedBy(requestDto.getUploadedBy())
                    .status(DocumentStatus.ACTIVE)
                    .build();

            Document savedDocument = documentRepository.save(document);

            // 2. Save DocumentVersion entry (Version 1 history)
            DocumentVersion version = DocumentVersion.builder()
                    .documentId(savedDocument.getId())
                    .versionNumber(1)
                    .originalFileName(originalFileName)
                    .s3Bucket(bucketName)
                    .objectKey(objectKey)
                    .s3VersionId(s3Response.versionId())
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .fileChecksum(s3Response.eTag())
                    .documentNumber(encryptedDocNumber)
                    .uploadedBy(requestDto.getUploadedBy())
                    .remarks(requestDto.getRemarks() != null ? requestDto.getRemarks() : "Initial upload")
                    .build();

            documentVersionRepository.save(version);

            return mapToDocumentResponseDto(savedDocument);
        } catch (Exception ex) {
            log.error("DB error after S3 upload. Rolling back S3 file: {}", objectKey, ex);
            s3StorageService.deleteFile(objectKey);
            throw new FileStorageException("Failed to save document metadata: " + ex.getMessage(), ex);
        }
    }

    @Override
    @Transactional
    public List<DocumentResponseDto> uploadMultipleDocuments(
            List<MultipartFile> files,
            List<DocumentItemUploadDto> metadataList,
            String uploadedBy) {

        if (files == null || files.isEmpty()) {
            throw new InvalidFileException("File list cannot be empty");
        }
        if (metadataList == null || metadataList.isEmpty()) {
            throw new InvalidFileException("Metadata list cannot be empty");
        }
        if (files.size() != metadataList.size()) {
            throw new InvalidFileException(String.format(
                    "Number of files (%d) does not match number of metadata items (%d)",
                    files.size(), metadataList.size()));
        }

        log.info("Uploading {} documents in batch with individual payloads. Uploaded by: {}",
                files.size(), uploadedBy);

        List<DocumentResponseDto> uploadedDocuments = new ArrayList<>();
        List<String> uploadedKeysForCleanup = new ArrayList<>();

        try {
            for (int i = 0; i < files.size(); i++) {
                MultipartFile file = files.get(i);
                DocumentItemUploadDto itemDto = metadataList.get(i);

                validateFile(file);
                validateItemPayload(itemDto, i);

                String trimmedResourceId = itemDto.getResourceId().trim();
                String originalFileName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "file_" + i);
                String objectKey = generateObjectKey(itemDto.getResourceType(), trimmedResourceId, originalFileName);

                PutObjectResponse s3Response = s3StorageService.uploadFile(file, objectKey);
                uploadedKeysForCleanup.add(objectKey);

                String encryptedDocNumber = encryptionService.encrypt(itemDto.getDocumentNumber());

                Document document = Document.builder()
                        .originalFileName(originalFileName)
                        .s3Bucket(bucketName)
                        .objectKey(objectKey)
                        .contentType(file.getContentType())
                        .fileSize(file.getSize())
                        .fileChecksum(s3Response.eTag())
                        .resourceType(itemDto.getResourceType())
                        .resourceId(trimmedResourceId)
                        .documentCategory(itemDto.getDocumentCategory())
                        .documentNumber(encryptedDocNumber)
                        .currentVersion(1)
                        .uploadedBy(uploadedBy)
                        .status(DocumentStatus.ACTIVE)
                        .build();

                Document savedDocument = documentRepository.save(document);

                DocumentVersion version = DocumentVersion.builder()
                        .documentId(savedDocument.getId())
                        .versionNumber(1)
                        .originalFileName(originalFileName)
                        .s3Bucket(bucketName)
                        .objectKey(objectKey)
                        .s3VersionId(s3Response.versionId())
                        .contentType(file.getContentType())
                        .fileSize(file.getSize())
                        .fileChecksum(s3Response.eTag())
                        .documentNumber(encryptedDocNumber)
                        .uploadedBy(uploadedBy)
                        .remarks(StringUtils.hasText(itemDto.getRemarks()) ? itemDto.getRemarks() : "Batch upload")
                        .build();

                documentVersionRepository.save(version);
                uploadedDocuments.add(mapToDocumentResponseDto(savedDocument));
            }
            return uploadedDocuments;
        } catch (Exception ex) {
            log.error("Error during batch upload. Cleaning up {} S3 files", uploadedKeysForCleanup.size(), ex);
            for (String key : uploadedKeysForCleanup) {
                try {
                    s3StorageService.deleteFile(key);
                } catch (Exception cleanupEx) {
                    log.warn("Failed to clean up S3 key: {}", key, cleanupEx);
                }
            }
            if (ex instanceof InvalidFileException || ex instanceof AccessDeniedException) {
                throw ex;
            }
            throw new FileStorageException("Failed to upload multiple documents: " + ex.getMessage(), ex);
        }
    }

    @Override
    @Transactional
    public DocumentResponseDto updateDocumentVersion(UUID documentId, MultipartFile file, String remarks, String documentNumber, String uploadedBy) {
        validateFile(file);

        Document existingDocument = documentRepository.findByIdAndStatus(documentId, DocumentStatus.ACTIVE)
                .orElseThrow(() -> new DocumentNotFoundException("Active document not found with ID: " + documentId));

        if (uploadedBy != null && !uploadedBy.isBlank() && existingDocument.getUploadedBy() != null
                && !existingDocument.getUploadedBy().equalsIgnoreCase(uploadedBy)) {
            throw new AccessDeniedException("You are not authorized to update this document");
        }

        int nextVersion = existingDocument.getCurrentVersion() + 1;
        String originalFileName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "file");
        String objectKey = generateObjectKey(existingDocument.getResourceType(), existingDocument.getResourceId(), originalFileName);

        log.info("Updating document {} to version {}. Key: {}", documentId, nextVersion, objectKey);

        PutObjectResponse s3Response = s3StorageService.uploadFile(file, objectKey);

        try {
            // Update documentNumber if a new one is provided; otherwise retain existing
            if (StringUtils.hasText(documentNumber)) {
                existingDocument.setDocumentNumber(encryptionService.encrypt(documentNumber));
            }

            // 1. Update main Document to point to the latest version
            existingDocument.setOriginalFileName(originalFileName);
            existingDocument.setObjectKey(objectKey);
            existingDocument.setContentType(file.getContentType());
            existingDocument.setFileSize(file.getSize());
            existingDocument.setFileChecksum(s3Response.eTag());
            existingDocument.setCurrentVersion(nextVersion);
            if (uploadedBy != null && !uploadedBy.isBlank()) {
                existingDocument.setUploadedBy(uploadedBy);
            }

            Document updatedDocument = documentRepository.save(existingDocument);

            // 2. Insert new DocumentVersion history record
            DocumentVersion version = DocumentVersion.builder()
                    .documentId(existingDocument.getId())
                    .versionNumber(nextVersion)
                    .originalFileName(originalFileName)
                    .s3Bucket(bucketName)
                    .objectKey(objectKey)
                    .s3VersionId(s3Response.versionId())
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .fileChecksum(s3Response.eTag())
                    .documentNumber(existingDocument.getDocumentNumber())
                    .uploadedBy(uploadedBy)
                    .remarks(remarks != null ? remarks : "Version " + nextVersion + " update")
                    .build();

            documentVersionRepository.save(version);

            return mapToDocumentResponseDto(updatedDocument);
        } catch (Exception ex) {
            log.error("DB error while updating document version. Rolling back S3 file: {}", objectKey, ex);
            s3StorageService.deleteFile(objectKey);
            throw new FileStorageException("Failed to update document version: " + ex.getMessage(), ex);
        }
    }

    // --- User scoped implementations (Enforces ownership: uploadedBy == currentUser) ---

    @Override
    @Transactional(readOnly = true)
    public DocumentResponseDto getDocumentById(UUID documentId, String currentUser, boolean isCaptain) {
        Document document = documentRepository.findByIdAndStatus(documentId, DocumentStatus.ACTIVE)
                .orElseThrow(() -> new DocumentNotFoundException("Active document not found with ID: " + documentId));
        validateReadAccess(document, currentUser, isCaptain);
        return mapToDocumentResponseDto(document);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponseDto> getDocumentsByResource(ResourceType resourceType, String resourceId, String currentUser, boolean isCaptain) {
        if (resourceType == null) {
            throw new InvalidFileException("Resource type is required");
        }
        if (!StringUtils.hasText(resourceId)) {
            throw new InvalidFileException("Resource ID is required and cannot be empty");
        }
        if (!StringUtils.hasText(currentUser) || "ANONYMOUS".equalsIgnoreCase(currentUser)) {
            throw new AccessDeniedException("Authentication is required to access your documents");
        }

        String trimmedResourceId = resourceId.trim();
        return documentRepository.findByResourceTypeAndResourceIdAndStatus(resourceType, trimmedResourceId, DocumentStatus.ACTIVE)
                .stream()
                .filter(doc -> isAuthorizedForResourceDocument(doc, currentUser, isCaptain))
                .map(this::mapToDocumentResponseDto)
                .toList();
    }

    private boolean isAuthorizedForResourceDocument(Document doc, String currentUser, boolean isCaptain) {
        if (doc.getUploadedBy() != null && doc.getUploadedBy().equalsIgnoreCase(currentUser)) {
            return true;
        }
        if (!isCaptain) {
            return false;
        }
        return doc.getResourceType() == ResourceType.VESSEL_SERVICE
                || doc.getDocumentCategory() == DocumentCategory.OWNER_SIGNATURE;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponseDto> getDocumentsByResourceFilter(DocumentFilterRequestDto filterDto, String currentUser, boolean isCaptain) {
        if (!StringUtils.hasText(currentUser) || "ANONYMOUS".equalsIgnoreCase(currentUser)) {
            throw new AccessDeniedException("Authentication is required to access your documents");
        }

        return fetchActiveDocumentsByFilter(filterDto).stream()
                .filter(doc -> isAuthorizedForResourceDocument(doc, currentUser, isCaptain))
                .map(this::mapToDocumentResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentVersionResponseDto> getDocumentVersions(UUID documentId, String currentUser, boolean isCaptain) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + documentId));
        validateReadAccess(document, currentUser, isCaptain);

        return documentVersionRepository.findByDocumentIdOrderByVersionNumberDesc(documentId)
                .stream()
                .map(this::mapToDocumentVersionResponseDto)
                .toList();
    }

    @Override
    @Transactional
    public void deleteDocument(UUID documentId, String currentUser) {
        Document document = documentRepository.findByIdAndStatus(documentId, DocumentStatus.ACTIVE)
                .orElseThrow(() -> new DocumentNotFoundException("Active document not found with ID: " + documentId));
        validateOwnership(document, currentUser);

        log.info("Soft deleting document: {} by user: {}", documentId, currentUser);
        document.setStatus(DocumentStatus.DELETED);
        documentRepository.save(document);
    }

    @Override
    @Transactional(readOnly = true)
    public ResponseInputStream<GetObjectResponse> downloadDocumentStream(UUID documentId, Integer versionNumber, String currentUser, boolean isCaptain) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + documentId));
        validateReadAccess(document, currentUser, isCaptain);

        if (versionNumber == null || versionNumber.equals(document.getCurrentVersion())) {
            return s3StorageService.downloadFileStream(document.getObjectKey(), null);
        }

        DocumentVersion version = documentVersionRepository.findByDocumentIdAndVersionNumber(documentId, versionNumber)
                .orElseThrow(() -> new DocumentNotFoundException("Version " + versionNumber + " not found for document ID: " + documentId));

        return s3StorageService.downloadFileStream(version.getObjectKey(), version.getS3VersionId());
    }

    // --- Admin / Officer Implementations (Bypasses ownership check) ---

    @Override
    @Transactional(readOnly = true)
    public DocumentResponseDto getDocumentByIdForAdmin(UUID documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + documentId));
        return mapToDocumentResponseDto(document);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponseDto> getDocumentsByResourceForAdmin(ResourceType resourceType, String resourceId) {
        if (resourceType == null) {
            throw new InvalidFileException("Resource type is required");
        }
        if (!StringUtils.hasText(resourceId)) {
            throw new InvalidFileException("Resource ID is required and cannot be empty");
        }
        return documentRepository.findByResourceTypeAndResourceIdAndStatus(resourceType, resourceId.trim(), DocumentStatus.ACTIVE)
                .stream()
                .map(this::mapToDocumentResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponseDto> getDocumentsByResourceFilterForAdmin(DocumentFilterRequestDto filterDto) {
        return fetchActiveDocumentsByFilter(filterDto).stream()
                .map(this::mapToDocumentResponseDto)
                .toList();
    }

    private List<Document> fetchActiveDocumentsByFilter(DocumentFilterRequestDto filterDto) {
        if (filterDto == null) {
            throw new InvalidFileException("Filter payload cannot be null");
        }
        if (filterDto.getResourceType() == null) {
            throw new InvalidFileException("Resource type is required");
        }
        if (!StringUtils.hasText(filterDto.getResourceId())) {
            throw new InvalidFileException("Resource ID is required and cannot be empty");
        }

        String trimmedResourceId = filterDto.getResourceId().trim();
        if (filterDto.getDocumentCategory() != null) {
            log.info("Fetching documents for resource: {}/{}, category: {}",
                    filterDto.getResourceType(), trimmedResourceId, filterDto.getDocumentCategory());
            return documentRepository.findByResourceTypeAndResourceIdAndDocumentCategoryAndStatus(
                    filterDto.getResourceType(),
                    trimmedResourceId,
                    filterDto.getDocumentCategory(),
                    DocumentStatus.ACTIVE);
        }

        log.info("Fetching all documents for resource: {}/{}",
                filterDto.getResourceType(), trimmedResourceId);
        return documentRepository.findByResourceTypeAndResourceIdAndStatus(
                filterDto.getResourceType(),
                trimmedResourceId,
                DocumentStatus.ACTIVE);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentVersionResponseDto> getDocumentVersionsForAdmin(UUID documentId) {
        if (!documentRepository.existsById(documentId)) {
            throw new DocumentNotFoundException("Document not found with ID: " + documentId);
        }
        return documentVersionRepository.findByDocumentIdOrderByVersionNumberDesc(documentId)
                .stream()
                .map(this::mapToDocumentVersionResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ResponseInputStream<GetObjectResponse> downloadDocumentStreamForAdmin(UUID documentId, Integer versionNumber) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + documentId));

        if (versionNumber == null || versionNumber.equals(document.getCurrentVersion())) {
            return s3StorageService.downloadFileStream(document.getObjectKey(), null);
        }

        DocumentVersion version = documentVersionRepository.findByDocumentIdAndVersionNumber(documentId, versionNumber)
                .orElseThrow(() -> new DocumentNotFoundException("Version " + versionNumber + " not found for document ID: " + documentId));

        return s3StorageService.downloadFileStream(version.getObjectKey(), version.getS3VersionId());
    }

    @Override
    @Transactional
    public void hardDeleteDocument(UUID documentId) {
        log.info("Permanently hard deleting document with ID: {}", documentId);
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + documentId));

        // 1. Fetch all versions from DB
        List<DocumentVersion> versions = documentVersionRepository.findByDocumentIdOrderByVersionNumberDesc(documentId);

        // 2. Delete each version from S3
        for (DocumentVersion version : versions) {
            try {
                s3StorageService.deleteFileVersion(version.getObjectKey(), version.getS3VersionId());
            } catch (Exception ex) {
                log.warn("Could not delete S3 version {} (key: {}): {}", version.getS3VersionId(), version.getObjectKey(), ex.getMessage());
            }
        }

        // 3. Ensure the current active document objectKey is also deleted from S3
        try {
            s3StorageService.deleteFile(document.getObjectKey());
        } catch (Exception ex) {
            log.warn("Could not delete active S3 file (key: {}): {}", document.getObjectKey(), ex.getMessage());
        }

        // 4. Delete versions from DB
        if (!versions.isEmpty()) {
            documentVersionRepository.deleteAll(versions);
        }

        // 5. Delete document from DB
        documentRepository.delete(document);
        log.info("Successfully hard deleted document {} and all its versions from S3 and DB", documentId);
    }

    private void validateReadAccess(Document document, String currentUser, boolean isCaptain) {
        if (currentUser == null || currentUser.isBlank() || "ANONYMOUS".equalsIgnoreCase(currentUser)) {
            throw new AccessDeniedException("Authentication is required to access this document");
        }
        if (document.getUploadedBy() != null && !isAuthorizedForResourceDocument(document, currentUser, isCaptain)) {
            throw new AccessDeniedException("You are not authorized to access this document");
        }
    }

    private void validateOwnership(Document document, String currentUser) {
        if (currentUser == null || currentUser.isBlank() || "ANONYMOUS".equalsIgnoreCase(currentUser)) {
            throw new AccessDeniedException("Authentication is required to access this document");
        }
        if (document.getUploadedBy() != null && !document.getUploadedBy().equalsIgnoreCase(currentUser)) {
            throw new AccessDeniedException("You are not authorized to access this document");
        }
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponseDto> getDocumentsByResourceIdForAdmin(String resourceId) {
        if (!StringUtils.hasText(resourceId)) {
            throw new InvalidFileException("Resource ID is required and cannot be empty");
        }
        return documentRepository.findByResourceIdAndStatus(resourceId.trim(), DocumentStatus.ACTIVE)
                .stream()
                .map(this::mapToDocumentResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponseDto> getCaptainSignatureDocumentsByResourceId(String resourceId) {
        if (!StringUtils.hasText(resourceId)) {
            throw new InvalidFileException("Resource ID is required and cannot be empty");
        }
        log.info("Fetching signature documents for CAPTAIN on resourceId: {}", resourceId);
        return documentRepository.findByResourceIdAndDocumentCategoryAndStatus(
                        resourceId.trim(),
                        DocumentCategory.OWNER_SIGNATURE,
                        DocumentStatus.ACTIVE)
                .stream()
                .map(this::mapToDocumentResponseDto)
                .toList();
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Uploaded file cannot be null or empty");
        }
    }

    private void validateUploadRequest(DocumentUploadRequestDto requestDto) {
        if (requestDto == null) {
            throw new InvalidFileException("Upload request metadata cannot be null");
        }
        if (requestDto.getResourceType() == null) {
            throw new InvalidFileException("Resource type is required");
        }
        if (!StringUtils.hasText(requestDto.getResourceId())) {
            throw new InvalidFileException("Resource ID is required and cannot be empty");
        }
        if (requestDto.getDocumentCategory() == null) {
            throw new InvalidFileException("Document category is required");
        }
    }

    private void validateItemPayload(DocumentItemUploadDto itemDto, int index) {
        if (itemDto == null) {
            throw new InvalidFileException("Metadata payload cannot be null for document at index " + index);
        }
        if (itemDto.getResourceType() == null) {
            throw new InvalidFileException("Resource type is required for document at index " + index);
        }
        if (!StringUtils.hasText(itemDto.getResourceId())) {
            throw new InvalidFileException("Resource ID is required and cannot be empty for document at index " + index);
        }
        if (itemDto.getDocumentCategory() == null) {
            throw new InvalidFileException("Document category is required for document at index " + index);
        }
    }

    private String generateObjectKey(ResourceType resourceType, String resourceId, String originalFileName) {
        return String.format("%s/%s_%s", resourceType.name(), UUID.randomUUID(), originalFileName);
    }

    private DocumentResponseDto mapToDocumentResponseDto(Document doc) {
        String viewUrl = s3StorageService.generatePresignedViewUrl(doc.getObjectKey(), null);
        String downloadUrl = s3StorageService.generatePresignedDownloadUrl(doc.getObjectKey(), doc.getOriginalFileName(), null);

        return DocumentResponseDto.builder()
                .id(doc.getId())
                .originalFileName(doc.getOriginalFileName())
                .contentType(doc.getContentType())
                .fileSize(doc.getFileSize())
                .fileChecksum(doc.getFileChecksum())
                .resourceType(doc.getResourceType())
                .resourceId(doc.getResourceId())
                .documentCategory(doc.getDocumentCategory())
                .currentVersion(doc.getCurrentVersion())
                .uploadedBy(doc.getUploadedBy())
                .status(doc.getStatus())
                .viewUrl(viewUrl)
                .downloadUrl(downloadUrl)
                .createdAt(doc.getCreatedAt())
                .updatedAt(doc.getUpdatedAt())
                .build();
    }

    private DocumentVersionResponseDto mapToDocumentVersionResponseDto(DocumentVersion version) {
        String downloadUrl = s3StorageService.generatePresignedDownloadUrl(version.getObjectKey(), version.getOriginalFileName(), null);

        return DocumentVersionResponseDto.builder()
                .id(version.getId())
                .documentId(version.getDocumentId())
                .versionNumber(version.getVersionNumber())
                .originalFileName(version.getOriginalFileName())
                .contentType(version.getContentType())
                .fileSize(version.getFileSize())
                .fileChecksum(version.getFileChecksum())
                .s3VersionId(version.getS3VersionId())
                .uploadedBy(version.getUploadedBy())
                .remarks(version.getRemarks())
                .downloadUrl(downloadUrl)
                .createdAt(version.getCreatedAt())
                .build();
    }
}
