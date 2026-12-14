package com.mpeda.app.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.dto.request.DocumentFilterRequestDto;
import com.mpeda.app.dto.request.DocumentItemUploadDto;
import com.mpeda.app.dto.request.DocumentUploadRequestDto;
import com.mpeda.app.dto.response.DocumentResponseDto;
import com.mpeda.app.dto.response.DocumentVersionResponseDto;
import com.mpeda.app.enums.DocumentCategory;
import com.mpeda.app.enums.ResourceType;
import com.mpeda.app.service.interfaces.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Document Management", description = "Enterprise APIs for uploading, versioning, viewing, streaming, and soft-deleting documents backed by AWS S3")
public class DocumentController {

        private final DocumentService documentService;
        private final ObjectMapper objectMapper = new ObjectMapper();

        @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        @Operation(summary = "Upload a single document [🔒 ANY_STAKEHOLDER]", description = "**Required Roles:** Any authenticated stakeholder (`VESSEL_OPERATOR`, `AGENT`, `EXPORTER`, `PROCESSING_UNIT`, `CAPTAIN`, `MPEDA_OFFICER`, `OPERATOR`, `ADMIN`, `SUPER_ADMIN`)\n\nUploads a single file to AWS S3 with AES-256 encryption, stores metadata in the database, and initializes version 1 in history. Uploader identity is extracted from the authenticated JWT token.")
        @ApiResponses({
                        @ApiResponse(responseCode = "201", description = "Document uploaded successfully (wrapped in ApiResponse<DocumentResponseDto>)"),
                        @ApiResponse(responseCode = "400", description = "Invalid request, missing required metadata, or file is empty"),
                        @ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @ApiResponse(responseCode = "413", description = "Payload Too Large: File size exceeds the configured maximum limit"),
                        @ApiResponse(responseCode = "415", description = "Unsupported Media Type: Request must use multipart/form-data"),
                        @ApiResponse(responseCode = "500", description = "Internal server error / S3 storage failure")
        })
        public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<DocumentResponseDto>> uploadDocument(
                        @Parameter(description = "* [REQUIRED] File to upload", required = true) @RequestPart("file") MultipartFile file,

                        @Parameter(description = "* [REQUIRED] Calling resource/module type (Allowed: IDENTITY_SERVICE, VESSEL_SERVICE, CATCH_SERVICE, LOGISTICS_SERVICE, MASTER_DATA_SERVICE)", required = true, example = "VESSEL_SERVICE") @RequestParam("resourceType") ResourceType resourceType,

                        @Parameter(description = "* [REQUIRED] Unique identifier of the resource (e.g. Vessel ID, User ID)", required = true, example = "VES_1001") @RequestParam("resourceId") String resourceId,

                        @Parameter(description = "* [REQUIRED] Category of document (Allowed: IDENTITY_DOCUMENTS, REGISTRATION_CERTIFICATE, OWNER_SIGNATURE, VESSEL_PHOTO)", required = true, example = "REGISTRATION_CERTIFICATE") @RequestParam("documentCategory") DocumentCategory documentCategory,

                        @Parameter(description = "[OPTIONAL] Document identification number (e.g. Aadhaar, PAN, Registration number). Saved encrypted in database.", example = "1234-5678-9012") @RequestParam(value = "documentNumber", required = false) String documentNumber,

                        @Parameter(description = "[OPTIONAL] Remarks or upload notes", example = "Initial registration certificate") @RequestParam(value = "remarks", required = false) String remarks) {

                DocumentUploadRequestDto requestDto = DocumentUploadRequestDto.builder()
                                .resourceType(resourceType)
                                .resourceId(resourceId)
                                .documentCategory(documentCategory)
                                .documentNumber(documentNumber)
                                .uploadedBy(getAuthenticatedUser())
                                .remarks(remarks)
                                .build();

                DocumentResponseDto response = documentService.uploadDocument(file, requestDto);
                return new ResponseEntity<>(com.mpeda.app.dto.response.ApiResponse
                                .success("Document uploaded successfully", response), HttpStatus.CREATED);
        }

        @PostMapping(value = "/upload-multiple", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        @Operation(summary = "Upload multiple documents with individual metadata payloads [🔒 ANY_STAKEHOLDER]", description = "**Required Roles:** Any authenticated stakeholder (`VESSEL_OPERATOR`, `AGENT`, `EXPORTER`, `PROCESSING_UNIT`, `CAPTAIN`, `MPEDA_OFFICER`, `OPERATOR`, `ADMIN`, `SUPER_ADMIN`)\n\nAccepts a list of files along with a matching JSON array of `DocumentItemUploadDto` metadata payloads (one per file, matched by index). Encrypts document numbers, uploads files to AWS S3 under their respective resource folders, and saves each document in DB. Automatically rolls back already-uploaded S3 files if any error occurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "201", description = "All documents uploaded successfully (wrapped in ApiResponse<List<DocumentResponseDto>>)"),
                        @ApiResponse(responseCode = "400", description = "File list/metadata is null/empty, count mismatch, or invalid metadata JSON"),
                        @ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @ApiResponse(responseCode = "413", description = "Payload Too Large: One or more files exceed the configured maximum limit"),
                        @ApiResponse(responseCode = "500", description = "Failed to upload one or more files (S3 rollback triggered)")
        })
        public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentResponseDto>>> uploadMultipleDocuments(
                        @Parameter(description = "* [REQUIRED] List of files to upload (must match metadata JSON array length and order)", required = true) @RequestPart("files") List<MultipartFile> files,

                        @Parameter(description = "* [REQUIRED] JSON array of DocumentItemUploadDto metadata payloads matching each file in the same order. Allowed resourceType: IDENTITY_SERVICE, VESSEL_SERVICE, CATCH_SERVICE, LOGISTICS_SERVICE, MASTER_DATA_SERVICE. Allowed documentCategory: IDENTITY_DOCUMENTS, REGISTRATION_CERTIFICATE, OWNER_SIGNATURE, VESSEL_PHOTO.", required = true, example = "[{\"resourceType\":\"IDENTITY_SERVICE\",\"resourceId\":\"USR_1001\",\"documentCategory\":\"IDENTITY_DOCUMENTS\",\"documentNumber\":\"1234-5678-9012\",\"remarks\":\"Owner Aadhaar\"},{\"resourceType\":\"VESSEL_SERVICE\",\"resourceId\":\"VES_2002\",\"documentCategory\":\"REGISTRATION_CERTIFICATE\",\"documentNumber\":\"RC-998877\"}]") @RequestPart("metadata") String metadataJson) {

                List<DocumentItemUploadDto> metadataList;
                try {
                        metadataList = objectMapper.readValue(metadataJson,
                                        new TypeReference<List<DocumentItemUploadDto>>() {
                                        });
                } catch (Exception ex) {
                        log.error("Failed to parse metadata JSON in uploadMultipleDocuments: {}", ex.getMessage(), ex);
                        throw new com.mpeda.app.exception.InvalidFileException(
                                        "Invalid metadata JSON format: " + ex.getMessage());
                }

                List<DocumentResponseDto> response = documentService.uploadMultipleDocuments(files, metadataList,
                                getAuthenticatedUser());
                return new ResponseEntity<>(
                                com.mpeda.app.dto.response.ApiResponse
                                                .success(files.size() + " documents uploaded successfully", response),
                                HttpStatus.CREATED);
        }

        @PostMapping(value = "/{id}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        @Operation(summary = "Upload a new version for an existing document [🔒 ANY_STAKEHOLDER]", description = "**Required Roles:** Any authenticated stakeholder (owner-scoped: `uploadedBy` must match caller)\n\nIncrements the version counter (e.g. 1 -> 2), saves the old version in audit history, and updates the main document pointer. Uploader identity is extracted securely from the JWT token.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "New version uploaded successfully (wrapped in ApiResponse<DocumentResponseDto>)"),
                        @ApiResponse(responseCode = "400", description = "File is empty or invalid"),
                        @ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @ApiResponse(responseCode = "403", description = "Access denied: Document was uploaded by another user"),
                        @ApiResponse(responseCode = "404", description = "Active document not found with given ID"),
                        @ApiResponse(responseCode = "413", description = "Payload Too Large: File size exceeds the configured maximum limit"),
                        @ApiResponse(responseCode = "500", description = "Storage failure during version update")
        })
        public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<DocumentResponseDto>> updateDocumentVersion(
                        @Parameter(description = "* [REQUIRED] Document UUID", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id,

                        @Parameter(description = "* [REQUIRED] New file version", required = true) @RequestPart("file") MultipartFile file,

                        @Parameter(description = "[OPTIONAL] Reason or remarks for update", example = "Annual renewal for 2026") @RequestParam(value = "remarks", required = false) String remarks,

                        @Parameter(description = "[OPTIONAL] Updated document number (e.g. Aadhaar/PAN). If omitted, existing document number is retained.", example = "1234-5678-9012") @RequestParam(value = "documentNumber", required = false) String documentNumber) {

                DocumentResponseDto response = documentService.updateDocumentVersion(id, file, remarks, documentNumber,
                                getAuthenticatedUser());
                return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse
                                .success("Document updated to new version successfully", response));
        }

        @GetMapping("/{id}")
        @Operation(summary = "Get document metadata by ID [🔒 ANY_STAKEHOLDER]", description = "**Required Roles:** Any authenticated stakeholder (`CAPTAIN` can also read `VESSEL_SERVICE` and `OWNER_SIGNATURE` documents; other stakeholders are owner-scoped to their own uploads)\n\nRetrieves metadata along with freshly generated AWS S3 pre-signed URLs for inline viewing and attachment downloading.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Document fetched successfully (wrapped in ApiResponse<DocumentResponseDto>)"),
                        @ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @ApiResponse(responseCode = "403", description = "Access denied: Document was uploaded by another user"),
                        @ApiResponse(responseCode = "404", description = "Active document not found")
        })
        public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<DocumentResponseDto>> getDocumentById(
                        @Parameter(description = "* [REQUIRED] Document UUID", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {

                DocumentResponseDto response = documentService.getDocumentById(id, getAuthenticatedUser(), isCaptain());
                return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Document fetched successfully",
                                response));
        }

        @GetMapping("/resource/{resourceType}/{resourceId}")
        @Operation(summary = "Get all documents for a specific resource [🔒 ANY_STAKEHOLDER]", description = "**Required Roles:** Any authenticated stakeholder (`SUPER_ADMIN`, `ADMIN`, `MPEDA_OFFICER`, `AGENT` receive all active documents for the resource; `CAPTAIN` receives their own uploads plus all active `VESSEL_SERVICE` documents and `OWNER_SIGNATURE` documents for the resource; other stakeholders are owner-scoped to their own uploads)\n\nFetches active documents linked to a resource by `resourceType` and `resourceId`.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Documents fetched successfully (wrapped in ApiResponse<List<DocumentResponseDto>>)"),
                        @ApiResponse(responseCode = "400", description = "Bad Request: Invalid resourceType enum value or empty resourceId"),
                        @ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token")
        })
        public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentResponseDto>>> getDocumentsByResource(
                        @Parameter(description = "* [REQUIRED] Resource module type (Allowed: IDENTITY_SERVICE, VESSEL_SERVICE, CATCH_SERVICE, LOGISTICS_SERVICE, MASTER_DATA_SERVICE)", required = true, example = "VESSEL_SERVICE") @PathVariable("resourceType") ResourceType resourceType,

                        @Parameter(description = "* [REQUIRED] Resource ID (e.g. Vessel ID, User ID)", required = true, example = "VES_1001") @PathVariable("resourceId") String resourceId) {

                List<DocumentResponseDto> response;
                if (isAdminOrOfficer() || hasAnyRole("AGENT")) {
                        response = documentService.getDocumentsByResourceForAdmin(resourceType, resourceId);
                } else {
                        response = documentService.getDocumentsByResource(resourceType, resourceId,
                                        getAuthenticatedUser(), isCaptain());
                }
                return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse
                                .success("Documents fetched successfully", response));
        }

        @PostMapping({ "/resource/filter" })
        @Operation(summary = "Get all documents for a specific resource with optional category filter [🔒 ANY_STAKEHOLDER]", description = "**Required Roles:** Any authenticated stakeholder (`SUPER_ADMIN`, `ADMIN`, `MPEDA_OFFICER` receive all active matching documents; `CAPTAIN` receives their own uploads plus all active `VESSEL_SERVICE` documents and `OWNER_SIGNATURE` documents matching the filter; other stakeholders are owner-scoped to their own uploads)\n\nFetches active documents linked to a resource via JSON payload. `resourceType` and `resourceId` are mandatory; `documentCategory` is optional. If category is omitted, returns all matching documents accessible to the caller for this resource.")
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
                        description = "Filter payload (* indicates mandatory fields: resourceType, resourceId)",
                        required = true,
                        content = @Content(
                                        mediaType = "application/json",
                                        schema = @Schema(implementation = DocumentFilterRequestDto.class),
                                        examples = {
                                                        @ExampleObject(
                                                                        name = "Filter by Resource and Category",
                                                                        summary = "Fetch documents matching resourceType, resourceId, and documentCategory",
                                                                        value = """
                                                                                        {
                                                                                          "resourceType": "VESSEL_SERVICE",
                                                                                          "resourceId": "VES_1001",
                                                                                          "documentCategory": "REGISTRATION_CERTIFICATE"
                                                                                        }
                                                                                        """
                                                        ),
                                                        @ExampleObject(
                                                                        name = "Filter All Categories for Resource",
                                                                        summary = "Fetch all caller-owned active documents for a resource",
                                                                        value = """
                                                                                        {
                                                                                          "resourceType": "VESSEL_SERVICE",
                                                                                          "resourceId": "VES_1001"
                                                                                        }
                                                                                        """
                                                        )
                                        }
                        )
        )
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Documents fetched successfully (wrapped in ApiResponse<List<DocumentResponseDto>>)"),
                        @ApiResponse(responseCode = "400", description = "Validation failed: missing or invalid resourceType or resourceId"),
                        @ApiResponse(responseCode = "401", description = "Unauthorized: Authentication required"),
                        @ApiResponse(responseCode = "403", description = "Access denied: Authentication required to access documents")
        })
        public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentResponseDto>>> getDocumentsByResourceFilter(
                        @Valid @RequestBody DocumentFilterRequestDto filterDto) {

                List<DocumentResponseDto> response;
                if (isAdminOrOfficer()) {
                        response = documentService.getDocumentsByResourceFilterForAdmin(filterDto);
                } else {
                        response = documentService.getDocumentsByResourceFilter(filterDto,
                                        getAuthenticatedUser(), isCaptain());
                }
                return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse
                                .success("Documents fetched successfully", response));
        }

        @GetMapping("/{id}/versions")
        @Operation(summary = "Get version history / audit trail for a document [🔒 ANY_STAKEHOLDER]", description = "**Required Roles:** Any authenticated stakeholder (`CAPTAIN` can also view version history for `VESSEL_SERVICE` and `OWNER_SIGNATURE` documents; other stakeholders are owner-scoped to their own uploads)\n\nReturns complete audit trail of all historical versions uploaded for this document.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Version history fetched successfully (wrapped in ApiResponse<List<DocumentVersionResponseDto>>)"),
                        @ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @ApiResponse(responseCode = "403", description = "Access denied: Document was uploaded by another user"),
                        @ApiResponse(responseCode = "404", description = "Document not found")
        })
        public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentVersionResponseDto>>> getDocumentVersions(
                        @Parameter(description = "* [REQUIRED] Document UUID", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {

                List<DocumentVersionResponseDto> response = documentService.getDocumentVersions(id,
                                getAuthenticatedUser(), isCaptain());
                return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse
                                .success("Document versions fetched successfully", response));
        }

        @DeleteMapping("/{id}")
        @Operation(summary = "Soft delete a document [🔒 ANY_STAKEHOLDER]", description = "**Required Roles:** Any authenticated stakeholder (owner-scoped: `uploadedBy` must match caller)\n\nMarks the document status as DELETED.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Document deleted successfully (wrapped in ApiResponse<Void>)"),
                        @ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @ApiResponse(responseCode = "403", description = "Access denied: Document was uploaded by another user"),
                        @ApiResponse(responseCode = "404", description = "Active document not found")
        })
        public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<Void>> deleteDocument(
                        @Parameter(description = "* [REQUIRED] Document UUID", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {

                documentService.deleteDocument(id, getAuthenticatedUser());
                return ResponseEntity
                                .ok(com.mpeda.app.dto.response.ApiResponse.success("Document deleted successfully"));
        }

        @DeleteMapping("/{id}/permanent")
        @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('MPEDA_OFFICER', 'ADMIN')")
        @Operation(summary = "Permanently hard delete document and all versions [🔒 MPEDA_OFFICER, ADMIN]", description = "**Required Roles:** MPEDA_OFFICER or ADMIN\n\nPermanently purges the document, all historical versions, their physical files from AWS S3, and records from the database.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Document and all its versions permanently deleted successfully (wrapped in ApiResponse<Void>)"),
                        @ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @ApiResponse(responseCode = "403", description = "Access denied: Requires MPEDA_OFFICER or ADMIN role"),
                        @ApiResponse(responseCode = "404", description = "Document not found with given ID"),
                        @ApiResponse(responseCode = "500", description = "Failure during permanent deletion from S3 or database")
        })
        public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<Void>> hardDeleteDocument(
                        @Parameter(description = "* [REQUIRED] Document UUID", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {

                documentService.hardDeleteDocument(id);
                return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse
                                .success("Document and all its versions permanently deleted successfully"));
        }

        @GetMapping("/{id}/download")
        @Operation(summary = "Stream raw document file bytes directly [🔒 ANY_STAKEHOLDER]", description = "**Required Roles:** Any authenticated stakeholder (`CAPTAIN` can also download `VESSEL_SERVICE` and `OWNER_SIGNATURE` documents; other stakeholders are owner-scoped to their own uploads)\n\nDirectly streams the raw file bytes from S3.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "File binary stream", content = @Content(mediaType = "application/octet-stream")),
                        @ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @ApiResponse(responseCode = "403", description = "Access denied: Document was uploaded by another user"),
                        @ApiResponse(responseCode = "404", description = "Document or version not found")
        })
        public ResponseEntity<InputStreamResource> downloadDocumentStream(
                        @Parameter(description = "* [REQUIRED] Document UUID", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id,

                        @Parameter(description = "[OPTIONAL] Version number. If omitted, streams the latest version.", example = "1") @RequestParam(value = "version", required = false) Integer versionNumber) {

                ResponseInputStream<GetObjectResponse> s3Stream = documentService.downloadDocumentStream(id,
                                versionNumber, getAuthenticatedUser(), isCaptain());
                GetObjectResponse s3Metadata = s3Stream.response();

                String contentType = s3Metadata.contentType() != null ? s3Metadata.contentType()
                                : MediaType.APPLICATION_OCTET_STREAM_VALUE;
                long contentLength = s3Metadata.contentLength() != null ? s3Metadata.contentLength() : -1;

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.parseMediaType(contentType));
                if (contentLength > 0) {
                        headers.setContentLength(contentLength);
                }

                return ResponseEntity.ok()
                                .headers(headers)
                                .body(new InputStreamResource(s3Stream));
        }

        private String getAuthenticatedUser() {
                org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder
                                .getContext().getAuthentication();
                if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                        return auth.getName();
                }
                return "ANONYMOUS";
        }

        private boolean isCaptain() {
                return hasAnyRole("CAPTAIN");
        }

        private boolean isAdminOrOfficer() {
                return hasAnyRole("SUPER_ADMIN", "ADMIN", "MPEDA_OFFICER");
        }

        private boolean hasAnyRole(String... roleNames) {
                org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder
                                .getContext().getAuthentication();
                if (auth == null || !auth.isAuthenticated()) {
                        return false;
                }
                for (org.springframework.security.core.GrantedAuthority authority : auth.getAuthorities()) {
                        String granted = authority.getAuthority();
                        if (granted == null) {
                                continue;
                        }
                        for (String role : roleNames) {
                                if (role.equalsIgnoreCase(granted) || ("ROLE_" + role).equalsIgnoreCase(granted)) {
                                        return true;
                                }
                        }
                }
                return false;
        }

        @GetMapping("/resource/{resourceId}")
        @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'CAPTAIN', 'AGENT')")
        @Operation(summary = "Get all documents for a resourceId across any resource type [🔒 SUPER_ADMIN, ADMIN, CAPTAIN, AGENT]", description = "**Required Roles:** SUPER_ADMIN, ADMIN, CAPTAIN, or AGENT\n\nRetrieves active documents whose `resourceId` matches, across all resource types and users. **Role Behavior:** `SUPER_ADMIN`, `ADMIN`, and `AGENT` receive all active documents for the `resourceId`; `CAPTAIN` receives only `OWNER_SIGNATURE` active documents for the `resourceId`.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Documents fetched successfully (wrapped in ApiResponse<List<DocumentResponseDto>>)"),
                        @ApiResponse(responseCode = "400", description = "Invalid or empty resourceId"),
                        @ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @ApiResponse(responseCode = "403", description = "Access denied: Requires SUPER_ADMIN, ADMIN, CAPTAIN, or AGENT role")
        })
        public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentResponseDto>>> getDocumentsByResourceId(
                        @Parameter(description = "* [REQUIRED] Resource ID (e.g. Vessel ID, User ID)", required = true, example = "VES_1001") @PathVariable("resourceId") String resourceId) {

                List<DocumentResponseDto> response;
                if (isCaptain()) {
                        response = documentService.getCaptainSignatureDocumentsByResourceId(resourceId);
                } else {
                        response = documentService.getDocumentsByResourceIdForAdmin(resourceId);
                }
                return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse
                                .success("Documents fetched successfully", response));
        }
}