package com.mpeda.app.service.interfaces;

import com.mpeda.app.dto.request.DocumentFilterRequestDto;
import com.mpeda.app.dto.request.DocumentItemUploadDto;
import com.mpeda.app.dto.request.DocumentUploadRequestDto;
import com.mpeda.app.dto.response.DocumentResponseDto;
import com.mpeda.app.dto.response.DocumentVersionResponseDto;
import com.mpeda.app.enums.ResourceType;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.util.List;
import java.util.UUID;

public interface DocumentService {

    DocumentResponseDto uploadDocument(MultipartFile file, DocumentUploadRequestDto requestDto);

    List<DocumentResponseDto> uploadMultipleDocuments(
            List<MultipartFile> files,
            List<DocumentItemUploadDto> metadataList,
            String uploadedBy);

    default DocumentResponseDto updateDocumentVersion(UUID documentId, MultipartFile file, String remarks, String uploadedBy) {
        return updateDocumentVersion(documentId, file, remarks, null, uploadedBy);
    }

    DocumentResponseDto updateDocumentVersion(UUID documentId, MultipartFile file, String remarks, String documentNumber, String uploadedBy);

    // --- User scoped operations (Enforces ownership check: uploadedBy == currentUser) ---
    DocumentResponseDto getDocumentById(UUID documentId, String currentUser, boolean isCaptain);

    default DocumentResponseDto getDocumentById(UUID documentId, String currentUser) {
        return getDocumentById(documentId, currentUser, false);
    }

    List<DocumentResponseDto> getDocumentsByResource(ResourceType resourceType, String resourceId, String currentUser, boolean isCaptain);

    default List<DocumentResponseDto> getDocumentsByResource(ResourceType resourceType, String resourceId, String currentUser) {
        return getDocumentsByResource(resourceType, resourceId, currentUser, false);
    }

    List<DocumentResponseDto> getDocumentsByResourceFilter(DocumentFilterRequestDto filterDto, String currentUser, boolean isCaptain);

    default List<DocumentResponseDto> getDocumentsByResourceFilter(DocumentFilterRequestDto filterDto, String currentUser) {
        return getDocumentsByResourceFilter(filterDto, currentUser, false);
    }

    List<DocumentResponseDto> getCaptainSignatureDocumentsByResourceId(String resourceId);

    List<DocumentVersionResponseDto> getDocumentVersions(UUID documentId, String currentUser, boolean isCaptain);

    default List<DocumentVersionResponseDto> getDocumentVersions(UUID documentId, String currentUser) {
        return getDocumentVersions(documentId, currentUser, false);
    }

    void deleteDocument(UUID documentId, String currentUser);

    ResponseInputStream<GetObjectResponse> downloadDocumentStream(UUID documentId, Integer versionNumber, String currentUser, boolean isCaptain);

    default ResponseInputStream<GetObjectResponse> downloadDocumentStream(UUID documentId, Integer versionNumber, String currentUser) {
        return downloadDocumentStream(documentId, versionNumber, currentUser, false);
    }

    // --- Admin / Officer operations (Bypasses ownership check for MPEDA_OFFICER / ADMIN) ---
    DocumentResponseDto getDocumentByIdForAdmin(UUID documentId);

    List<DocumentResponseDto> getDocumentsByResourceForAdmin(ResourceType resourceType, String resourceId);

    List<DocumentResponseDto> getDocumentsByResourceFilterForAdmin(DocumentFilterRequestDto filterDto);

    List<DocumentVersionResponseDto> getDocumentVersionsForAdmin(UUID documentId);

    ResponseInputStream<GetObjectResponse> downloadDocumentStreamForAdmin(UUID documentId, Integer versionNumber);

    void hardDeleteDocument(UUID documentId);

    List<DocumentResponseDto> getDocumentsByResourceIdForAdmin(String resourceId);
}
