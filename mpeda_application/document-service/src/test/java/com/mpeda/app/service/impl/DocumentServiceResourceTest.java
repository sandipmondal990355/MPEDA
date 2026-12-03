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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
    void getDocumentsByResource_captainGetsOwnerSignatureAndOwnUploads() {
        Document ownerRc = buildDoc("VESSEL_SERVICE/rc.pdf", "rc.pdf", DocumentCategory.REGISTRATION_CERTIFICATE, "VO-001");
        Document ownerSig = buildDoc("VESSEL_SERVICE/sig.png", "sig.png", DocumentCategory.OWNER_SIGNATURE, "VO-001");

        when(documentRepository.findByResourceTypeAndResourceIdAndStatus(
                ResourceType.VESSEL_SERVICE, VESSEL_ID, DocumentStatus.ACTIVE))
                .thenReturn(List.of(ownerRc, ownerSig));

        List<DocumentResponseDto> result = documentService.getDocumentsByResource(
                ResourceType.VESSEL_SERVICE, VESSEL_ID, "CAP-001", true);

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
    void getDocumentsByResourceFilter_captainWithCategoryFiltersRespectsCategoryAndOwnership() {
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

        assertThat(result).isEmpty();
    }

    private Document buildDoc(String key, String fileName, DocumentCategory category, String uploadedBy) {
        return Document.builder()
                .id(UUID.randomUUID())
                .originalFileName(fileName)
                .s3Bucket("mpeda-bucket")
                .objectKey(key)
                .contentType("application/pdf")
                .fileSize(1024L)
                .resourceType(ResourceType.VESSEL_SERVICE)
                .resourceId(VESSEL_ID)
                .documentCategory(category)
                .currentVersion(1)
                .uploadedBy(uploadedBy)
                .status(DocumentStatus.ACTIVE)
                .build();
    }
}
