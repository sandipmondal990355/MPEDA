package com.mpeda.app.controller;

import com.mpeda.app.dto.request.DocumentFilterRequestDto;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.DocumentResponseDto;
import com.mpeda.app.enums.DocumentCategory;
import com.mpeda.app.enums.ResourceType;
import com.mpeda.app.service.interfaces.DocumentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentControllerResourceTest {

    @Mock
    private DocumentService documentService;

    @InjectMocks
    private DocumentController documentController;

    private static final String VESSEL_ID = "5cf8918a-a6dc-4a8d-872a-df9f8fea9cf8";

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getDocumentsByResource_superAdminBypassesOwnershipFilter() {
        authenticate("SUPER-ADMIN-1", "ROLE_SUPER_ADMIN");
        DocumentResponseDto dto = DocumentResponseDto.builder()
                .id(UUID.randomUUID())
                .resourceType(ResourceType.VESSEL_SERVICE)
                .resourceId(VESSEL_ID)
                .uploadedBy("VO-001")
                .build();
        when(documentService.getDocumentsByResourceForAdmin(ResourceType.VESSEL_SERVICE, VESSEL_ID))
                .thenReturn(List.of(dto));

        ResponseEntity<ApiResponse<List<DocumentResponseDto>>> response =
                documentController.getDocumentsByResource(ResourceType.VESSEL_SERVICE, VESSEL_ID);

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().data()).hasSize(1);
        verify(documentService).getDocumentsByResourceForAdmin(ResourceType.VESSEL_SERVICE, VESSEL_ID);
        verifyNoMoreInteractions(documentService);
    }

    @Test
    void getDocumentsByResource_adminAndMpedaOfficerBypassOwnershipFilter() {
        authenticate("OFFICER-1", "ROLE_MPEDA_OFFICER");
        when(documentService.getDocumentsByResourceForAdmin(ResourceType.VESSEL_SERVICE, VESSEL_ID))
                .thenReturn(List.of());

        documentController.getDocumentsByResource(ResourceType.VESSEL_SERVICE, VESSEL_ID);

        verify(documentService).getDocumentsByResourceForAdmin(ResourceType.VESSEL_SERVICE, VESSEL_ID);
        verifyNoMoreInteractions(documentService);
    }

    @Test
    void getDocumentsByResource_captainPassesIsCaptainTrue() {
        authenticate("CAP-001", "ROLE_CAPTAIN");
        when(documentService.getDocumentsByResource(ResourceType.VESSEL_SERVICE, VESSEL_ID, "CAP-001", true))
                .thenReturn(List.of());

        documentController.getDocumentsByResource(ResourceType.VESSEL_SERVICE, VESSEL_ID);

        verify(documentService).getDocumentsByResource(ResourceType.VESSEL_SERVICE, VESSEL_ID, "CAP-001", true);
        verifyNoMoreInteractions(documentService);
    }

    @Test
    void getDocumentsByResource_vesselOperatorUsesOwnerScopedLookup() {
        authenticate("VO-001", "ROLE_VESSEL_OPERATOR");
        when(documentService.getDocumentsByResource(ResourceType.VESSEL_SERVICE, VESSEL_ID, "VO-001", false))
                .thenReturn(List.of());

        documentController.getDocumentsByResource(ResourceType.VESSEL_SERVICE, VESSEL_ID);

        verify(documentService).getDocumentsByResource(ResourceType.VESSEL_SERVICE, VESSEL_ID, "VO-001", false);
        verifyNoMoreInteractions(documentService);
    }

    @Test
    void getDocumentsByResourceFilter_superAdminBypassesOwnershipFilter() {
        authenticate("SUPER-ADMIN-1", "ROLE_SUPER_ADMIN");
        DocumentFilterRequestDto filterDto = DocumentFilterRequestDto.builder()
                .resourceType(ResourceType.VESSEL_SERVICE)
                .resourceId(VESSEL_ID)
                .documentCategory(DocumentCategory.REGISTRATION_CERTIFICATE)
                .build();
        when(documentService.getDocumentsByResourceFilterForAdmin(filterDto)).thenReturn(List.of());

        documentController.getDocumentsByResourceFilter(filterDto);

        verify(documentService).getDocumentsByResourceFilterForAdmin(filterDto);
        verifyNoMoreInteractions(documentService);
    }

    @Test
    void getDocumentsByResourceFilter_captainDelegatesWithIsCaptainTrue() {
        authenticate("CAP-001", "ROLE_CAPTAIN");
        DocumentFilterRequestDto filterDto = DocumentFilterRequestDto.builder()
                .resourceType(ResourceType.VESSEL_SERVICE)
                .resourceId(VESSEL_ID)
                .build();
        when(documentService.getDocumentsByResourceFilter(filterDto, "CAP-001", true)).thenReturn(List.of());

        documentController.getDocumentsByResourceFilter(filterDto);

        verify(documentService).getDocumentsByResourceFilter(filterDto, "CAP-001", true);
        verifyNoMoreInteractions(documentService);
    }

    @Test
    void getDocumentById_captainDelegatesWithIsCaptainTrue() {
        authenticate("CAP-001", "ROLE_CAPTAIN");
        UUID docId = UUID.randomUUID();
        when(documentService.getDocumentById(docId, "CAP-001", true))
                .thenReturn(DocumentResponseDto.builder().id(docId).build());

        documentController.getDocumentById(docId);

        verify(documentService).getDocumentById(docId, "CAP-001", true);
        verifyNoMoreInteractions(documentService);
    }

    @Test
    void getDocumentVersions_captainDelegatesWithIsCaptainTrue() {
        authenticate("CAP-001", "ROLE_CAPTAIN");
        UUID docId = UUID.randomUUID();
        when(documentService.getDocumentVersions(docId, "CAP-001", true)).thenReturn(List.of());

        documentController.getDocumentVersions(docId);

        verify(documentService).getDocumentVersions(docId, "CAP-001", true);
        verifyNoMoreInteractions(documentService);
    }

    @Test
    void getDocumentsByResource_agentBypassesOwnershipFilter() {
        authenticate("AGENT-001", "ROLE_AGENT");
        when(documentService.getDocumentsByResourceForAdmin(ResourceType.VESSEL_SERVICE, VESSEL_ID))
                .thenReturn(List.of());

        documentController.getDocumentsByResource(ResourceType.VESSEL_SERVICE, VESSEL_ID);

        verify(documentService).getDocumentsByResourceForAdmin(ResourceType.VESSEL_SERVICE, VESSEL_ID);
        verifyNoMoreInteractions(documentService);
    }

    @Test
    void getDocumentsByResourceId_agentFetchesAllActiveDocumentsForResourceId() {
        authenticate("AGENT-001", "ROLE_AGENT");
        when(documentService.getDocumentsByResourceIdForAdmin(VESSEL_ID)).thenReturn(List.of());

        documentController.getDocumentsByResourceId(VESSEL_ID);

        verify(documentService).getDocumentsByResourceIdForAdmin(VESSEL_ID);
        verifyNoMoreInteractions(documentService);
    }

    private void authenticate(String userId, String role) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                userId, null, List.of(new SimpleGrantedAuthority(role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
