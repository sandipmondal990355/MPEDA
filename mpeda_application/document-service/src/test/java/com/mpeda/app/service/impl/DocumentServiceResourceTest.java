package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.DocumentFilterRequestDto;
import com.mpeda.app.dto.response.DocumentResponseDto;
import com.mpeda.app.entity.Document;
import com.mpeda.app.enums.DocumentCategory;
import com.mpeda.app.enums.DocumentStatus;
import com.mpeda.app.enums.ResourceType;
import com.mpeda.app.exception.InvalidFileException;
import com.mpeda.app.repository.DocumentRepository;
import com.mpeda.app.repository.DocumentVersionRepository;
import com.mpeda.app.security.EncryptionService;
import com.mpeda.app.service.interfaces.S3StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class DocumentServiceResourceTest {

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private DocumentVersionRepository documentVersionRepository;

    @Mock
    private S3StorageService s3StorageService;

    @Mock
    private EncryptionService encryptionService;

    @InjectMocks
    private DocumentServiceImpl documentService;

    private static final String VESSEL_ID = "5cf8918a-a6dc-4a8d-872a-df9f8fea9cf8";

    @BeforeEach
    void setUp() {
        lenient().when(s3StorageService.generatePresignedViewUrl("VESSEL_SERVICE/rc.pdf", null))
                .thenReturn("https://s3.example/view/rc.pdf");
        lenient().when(s3StorageService.generatePresignedDownloadUrl("VESSEL_SERVICE/rc.pdf", "rc.pdf", null))
                .thenReturn("https://s3.example/download/rc.pdf");
        lenient().when(s3StorageService.generatePresignedViewUrl("VESSEL_SERVICE/sig.png", null))
                .thenReturn("https://s3.example/view/sig.png");
        lenient().when(s3StorageService.generatePresignedDownloadUrl("VESSEL_SERVICE/sig.png", "sig.png", null))
                .thenReturn("https://s3.example/download/sig.png");
        lenient().when(s3StorageService.generatePresignedViewUrl("VESSEL_SERVICE/photo.jpg", null))
                .thenReturn("https://s3.example/view/photo.jpg");
        lenient().when(s3StorageService.generatePresignedDownloadUrl("VESSEL_SERVICE/photo.jpg", "photo.jpg", null))
                .thenReturn("https://s3.example/download/photo.jpg");
        lenient().when(s3StorageService.generatePresignedViewUrl("IDENTITY_SERVICE/aadhaar.pdf", null))
                .thenReturn("https://s3.example/view/aadhaar.pdf");
        lenient().when(s3StorageService.generatePresignedDownloadUrl("IDENTITY_SERVICE/aadhaar.pdf", "aadhaar.pdf", null))
                .thenReturn("https://s3.example/download/aadhaar.pdf");
    }

    @Test
    void getDocumentsByResourceForAdmin_returnsAllActiveDocumentsAcrossUploaders() {
        Document ownerRc = buildDoc("VESSEL_SERVICE/rc.pdf", "rc.pdf", DocumentCategory.REGISTRATION_CERTIFICATE, "VO-001");
        Document ownerSig = buildDoc("VESSEL_SERVICE/sig.png", "sig.png", DocumentCategory.OWNER_SIGNATURE, "VO-001");

        when(documentRepository.findByResourceTypeAndResourceIdAndStatus(
                ResourceType.VESSEL_SERVICE, VESSEL_ID, DocumentStatus.ACTIVE))
                .thenReturn(List.of(ownerRc, ownerSig));

        List<DocumentResponseDto> result = documentService.getDocumentsByResourceForAdmin(
                ResourceType.VESSEL_SERVICE, "  " + VESSEL_ID + "  ");

        assertThat(result).hasSize(2);
        assertThat(result).extracting(DocumentResponseDto::getOriginalFileName)
                .containsExactly("rc.pdf", "sig.png");
        verify(documentRepository).findByResourceTypeAndResourceIdAndStatus(
                ResourceType.VESSEL_SERVICE, VESSEL_ID, DocumentStatus.ACTIVE);
    }

    @Test
    void getDocumentsByResource_regularUserOnlyGetsOwnUploads() {
        Document ownDoc = buildDoc("VESSEL_SERVICE/rc.pdf", "rc.pdf", DocumentCategory.REGISTRATION_CERTIFICATE, "VO-001");
        Document otherDoc = buildDoc("VESSEL_SERVICE/sig.png", "sig.png", DocumentCategory.OWNER_SIGNATURE, "VO-002");

        when(documentRepository.findByResourceTypeAndResourceIdAndStatus(
                ResourceType.VESSEL_SERVICE, VESSEL_ID, DocumentStatus.ACTIVE))
                .thenReturn(List.of(ownDoc, otherDoc));

        List<DocumentResponseDto> result = documentService.getDocumentsByResource(
                ResourceType.VESSEL_SERVICE, VESSEL_ID, "VO-001", false);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getOriginalFileName()).isEqualTo("rc.pdf");
    }

    @Test
    void getDocumentsByResource_captainGetsAllVesselServiceDocumentsUploadedByOwner() {
        Document ownerRc = buildDoc("VESSEL_SERVICE/rc.pdf", "rc.pdf", DocumentCategory.REGISTRATION_CERTIFICATE, "MPEDA-VO-2026-68793");
        Document ownerPhoto = buildDoc("VESSEL_SERVICE/photo.jpg", "photo.jpg", DocumentCategory.VESSEL_PHOTO, "MPEDA-VO-2026-68793");

        when(documentRepository.findByResourceTypeAndResourceIdAndStatus(
                ResourceType.VESSEL_SERVICE, VESSEL_ID, DocumentStatus.ACTIVE))
                .thenReturn(List.of(ownerRc, ownerPhoto));

        List<DocumentResponseDto> result = documentService.getDocumentsByResource(
                ResourceType.VESSEL_SERVICE, VESSEL_ID, "MPEDA-MOB-CP-2026-81195", true);

        assertThat(result).hasSize(2);
        assertThat(result).extracting(DocumentResponseDto::getDocumentCategory)
                .containsExactly(DocumentCategory.REGISTRATION_CERTIFICATE, DocumentCategory.VESSEL_PHOTO);
    }

    @Test
    void getDocumentsByResource_captainOnlyGetsOwnOrOwnerSignatureForNonVesselResources() {
        Document otherIdentityDoc = buildDoc(
                ResourceType.IDENTITY_SERVICE, "IDENTITY_SERVICE/aadhaar.pdf", "aadhaar.pdf",
                DocumentCategory.IDENTITY_DOCUMENTS, "VO-001");
        Document ownerSigDoc = buildDoc(
                ResourceType.IDENTITY_SERVICE, "VESSEL_SERVICE/sig.png", "sig.png",
                DocumentCategory.OWNER_SIGNATURE, "VO-001");

        when(documentRepository.findByResourceTypeAndResourceIdAndStatus(
                ResourceType.IDENTITY_SERVICE, "VO-001", DocumentStatus.ACTIVE))
                .thenReturn(List.of(otherIdentityDoc, ownerSigDoc));

        List<DocumentResponseDto> result = documentService.getDocumentsByResource(
                ResourceType.IDENTITY_SERVICE, "VO-001", "CAP-001", true);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getDocumentCategory()).isEqualTo(DocumentCategory.OWNER_SIGNATURE);
    }

    @Test
    void getDocumentsByResource_blankResourceIdThrowsInvalidFileException() {
        assertThatThrownBy(() -> documentService.getDocumentsByResource(
                ResourceType.VESSEL_SERVICE, "   ", "VO-001", false))
                .isInstanceOf(InvalidFileException.class);
    }

    @Test
    void getDocumentsByResourceFilterForAdmin_returnsAllMatchingDocumentsAcrossUploaders() {
        Document ownerRc = buildDoc("VESSEL_SERVICE/rc.pdf", "rc.pdf", DocumentCategory.REGISTRATION_CERTIFICATE, "VO-001");
        DocumentFilterRequestDto filterDto = DocumentFilterRequestDto.builder()
                .resourceType(ResourceType.VESSEL_SERVICE)
                .resourceId("  " + VESSEL_ID + "  ")
                .documentCategory(DocumentCategory.REGISTRATION_CERTIFICATE)
                .build();

        when(documentRepository.findByResourceTypeAndResourceIdAndDocumentCategoryAndStatus(
                ResourceType.VESSEL_SERVICE, VESSEL_ID, DocumentCategory.REGISTRATION_CERTIFICATE, DocumentStatus.ACTIVE))
                .thenReturn(List.of(ownerRc));

        List<DocumentResponseDto> result = documentService.getDocumentsByResourceFilterForAdmin(filterDto);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getOriginalFileName()).isEqualTo("rc.pdf");
    }

    @Test
    void getDocumentsByResourceFilter_captainGetsVesselServiceDocumentByCategory() {
        Document ownerRc = buildDoc("VESSEL_SERVICE/rc.pdf", "rc.pdf", DocumentCategory.REGISTRATION_CERTIFICATE, "VO-001");
        DocumentFilterRequestDto filterDto = DocumentFilterRequestDto.builder()
                .resourceType(ResourceType.VESSEL_SERVICE)
                .resourceId(VESSEL_ID)
                .documentCategory(DocumentCategory.REGISTRATION_CERTIFICATE)
                .build();

        when(documentRepository.findByResourceTypeAndResourceIdAndDocumentCategoryAndStatus(
                ResourceType.VESSEL_SERVICE, VESSEL_ID, DocumentCategory.REGISTRATION_CERTIFICATE, DocumentStatus.ACTIVE))
                .thenReturn(List.of(ownerRc));

        List<DocumentResponseDto> result = documentService.getDocumentsByResourceFilter(filterDto, "CAP-001", true);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getOriginalFileName()).isEqualTo("rc.pdf");
    }

    @Test
    void getDocumentsByResourceFilter_captainCannotAccessOtherUsersIdentityDocuments() {
        Document otherIdentityDoc = buildDoc(
                ResourceType.IDENTITY_SERVICE, "IDENTITY_SERVICE/aadhaar.pdf", "aadhaar.pdf",
                DocumentCategory.IDENTITY_DOCUMENTS, "VO-001");
        DocumentFilterRequestDto filterDto = DocumentFilterRequestDto.builder()
                .resourceType(ResourceType.IDENTITY_SERVICE)
                .resourceId("VO-001")
                .documentCategory(DocumentCategory.IDENTITY_DOCUMENTS)
                .build();

        when(documentRepository.findByResourceTypeAndResourceIdAndDocumentCategoryAndStatus(
                ResourceType.IDENTITY_SERVICE, "VO-001", DocumentCategory.IDENTITY_DOCUMENTS, DocumentStatus.ACTIVE))
                .thenReturn(List.of(otherIdentityDoc));

        List<DocumentResponseDto> result = documentService.getDocumentsByResourceFilter(filterDto, "CAP-001", true);

        assertThat(result).isEmpty();
    }

    @Test
    void getDocumentById_captainCanReadVesselServiceDocumentUploadedByOwner() {
        Document ownerRc = buildDoc("VESSEL_SERVICE/rc.pdf", "rc.pdf", DocumentCategory.REGISTRATION_CERTIFICATE, "VO-001");
        when(documentRepository.findByIdAndStatus(ownerRc.getId(), DocumentStatus.ACTIVE))
                .thenReturn(Optional.of(ownerRc));

        DocumentResponseDto result = documentService.getDocumentById(ownerRc.getId(), "CAP-001", true);

        assertThat(result.getOriginalFileName()).isEqualTo("rc.pdf");
    }

    @Test
    void getDocumentById_captainDeniedOtherUsersIdentityDocument() {
        Document otherIdentityDoc = buildDoc(
                ResourceType.IDENTITY_SERVICE, "IDENTITY_SERVICE/aadhaar.pdf", "aadhaar.pdf",
                DocumentCategory.IDENTITY_DOCUMENTS, "VO-001");
        when(documentRepository.findByIdAndStatus(otherIdentityDoc.getId(), DocumentStatus.ACTIVE))
                .thenReturn(Optional.of(otherIdentityDoc));

        assertThatThrownBy(() -> documentService.getDocumentById(otherIdentityDoc.getId(), "CAP-001", true))
                .isInstanceOf(AccessDeniedException.class);
    }

    private Document buildDoc(String key, String fileName, DocumentCategory category, String uploadedBy) {
        return buildDoc(ResourceType.VESSEL_SERVICE, key, fileName, category, uploadedBy);
    }

    private Document buildDoc(ResourceType resourceType, String key, String fileName, DocumentCategory category, String uploadedBy) {
        return Document.builder()
                .id(UUID.randomUUID())
                .originalFileName(fileName)
                .s3Bucket("mpeda-bucket")
                .objectKey(key)
                .contentType("application/pdf")
                .fileSize(1024L)
                .resourceType(resourceType)
                .resourceId(VESSEL_ID)
                .documentCategory(category)
                .currentVersion(1)
                .uploadedBy(uploadedBy)
                .status(DocumentStatus.ACTIVE)
                .build();
    }
}
