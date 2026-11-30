//package com.mpeda.app.controller;
//
//import com.fasterxml.jackson.core.type.TypeReference;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.mpeda.app.dto.request.DocumentItemUploadDto;
//import com.mpeda.app.dto.request.DocumentUploadRequestDto;
//import com.mpeda.app.dto.response.DocumentResponseDto;
//import com.mpeda.app.dto.response.DocumentVersionResponseDto;
//import com.mpeda.app.enums.ResourceType;
//import com.mpeda.app.service.interfaces.DocumentService;
//import io.swagger.v3.oas.annotations.Operation;
//import io.swagger.v3.oas.annotations.Parameter;
//import io.swagger.v3.oas.annotations.media.ArraySchema;
//import io.swagger.v3.oas.annotations.media.Content;
//import io.swagger.v3.oas.annotations.media.Schema;
//import io.swagger.v3.oas.annotations.responses.ApiResponse;
//import io.swagger.v3.oas.annotations.responses.ApiResponses;
//import io.swagger.v3.oas.annotations.tags.Tag;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.core.io.InputStreamResource;
//import org.springframework.http.HttpHeaders;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.MediaType;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//import org.springframework.web.multipart.MultipartFile;
//import software.amazon.awssdk.core.ResponseInputStream;
//import software.amazon.awssdk.services.s3.model.GetObjectResponse;
//
//import java.util.List;
//import java.util.UUID;
//
//@Slf4j
//@RestController
//@RequestMapping("/api/v1/documents")
//@RequiredArgsConstructor
//@Tag(name = "Document Management", description = "Enterprise APIs for uploading, versioning, viewing, streaming, and soft-deleting documents backed by AWS S3")
//public class DocumentController {
//
//    private final DocumentService documentService;
//    private final ObjectMapper objectMapper = new ObjectMapper();
//
//    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
//    @Operation(
//            summary = "Upload a single document",
//            description = "Uploads a single file to AWS S3 with AES-256 encryption, stores metadata in the database, and initializes version 1 in history."
//    )
//    @ApiResponses({
//            @ApiResponse(responseCode = "201", description = "Document uploaded successfully",
//                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = DocumentResponseDto.class))),
//            @ApiResponse(responseCode = "400", description = "Invalid request or file is empty"),
//            @ApiResponse(responseCode = "413", description = "File size exceeds the allowed limit"),
//            @ApiResponse(responseCode = "500", description = "Internal server error / S3 storage failure")
//    })
//    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<DocumentResponseDto>> uploadDocument(
//            @Parameter(description = "File to upload", required = true)
//            @RequestPart("file") MultipartFile file,
//
//            @Parameter(description = "Calling resource/module type", required = true, example = "VESSEL_SERVICE")
//            @RequestParam("resourceType") ResourceType resourceType,
//
//            @Parameter(description = "Unique identifier of the resource (e.g. Vessel ID, User ID)", required = true, example = "VES_1001")
//            @RequestParam("resourceId") String resourceId,
//
//            @Parameter(description = "Category of document", required = true, example = "REGISTRATION_CERTIFICATE")
//            @RequestParam("documentCategory") String documentCategory,
//
//            @Parameter(description = "Optional document identification number (e.g. Aadhaar, PAN, Registration number). Saved encrypted in database.", example = "1234-5678-9012")
//            @RequestParam(value = "documentNumber", required = false) String documentNumber,
//
//            @Parameter(description = "Optional remarks or upload notes", example = "Initial registration certificate")
//            @RequestParam(value = "remarks", required = false) String remarks) {
//
//        DocumentUploadRequestDto requestDto = DocumentUploadRequestDto.builder()
//                .resourceType(resourceType)
//                .resourceId(resourceId)
//                .documentCategory(documentCategory)
//                .documentNumber(documentNumber)
//                .uploadedBy(getAuthenticatedUser())
//                .remarks(remarks)
//                .build();
//
//        DocumentResponseDto response = documentService.uploadDocument(file, requestDto);
//        return new ResponseEntity<>(com.mpeda.app.dto.response.ApiResponse.success("Document uploaded successfully", response), HttpStatus.CREATED);
//    }
//
//    @PostMapping(value = "/upload-multiple", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
//    @Operation(
//            summary = "Upload multiple documents with individual metadata payloads",
//            description = "Accepts a list of files along with a matching JSON array of metadata payloads (one per file). Encrypts document numbers, uploads files to AWS S3 under their respective resource folders, and saves each document in DB. Automatically rolls back already-uploaded S3 files if any error occurs."
//    )
//    @ApiResponses({
//            @ApiResponse(responseCode = "201", description = "All documents uploaded successfully",
//                    content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = DocumentResponseDto.class)))),
//            @ApiResponse(responseCode = "400", description = "File list is null/empty or metadata mismatch"),
//            @ApiResponse(responseCode = "500", description = "Failed to upload one or more files")
//    })
//    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentResponseDto>>> uploadMultipleDocuments(
//            @Parameter(description = "List of files to upload", required = true)
//            @RequestPart("files") List<MultipartFile> files,
//
//            @Parameter(description = "JSON array of metadata payloads matching each file in the same order. Example: [{\"resourceType\":\"USER_SERVICE\",\"resourceId\":\"USR_1001\",\"documentCategory\":\"AADHAAR_CARD\",\"documentNumber\":\"1234-5678-9012\",\"remarks\":\"Owner Aadhaar\"},{\"resourceType\":\"VESSEL_SERVICE\",\"resourceId\":\"VES_2002\",\"documentCategory\":\"REGISTRATION_CERTIFICATE\",\"documentNumber\":\"RC-998877\"}]", required = true)
//            @RequestPart("metadata") String metadataJson) {
//
//        List<DocumentItemUploadDto> metadataList;
//        try {
//            metadataList = objectMapper.readValue(metadataJson, new TypeReference<List<DocumentItemUploadDto>>() {});
//        } catch (Exception ex) {
//            log.error("Failed to parse metadata JSON in uploadMultipleDocuments: {}", ex.getMessage(), ex);
//            throw new com.mpeda.app.exception.InvalidFileException("Invalid metadata JSON format: " + ex.getMessage());
//        }
//
//        List<DocumentResponseDto> response = documentService.uploadMultipleDocuments(files, metadataList, getAuthenticatedUser());
//        return new ResponseEntity<>(com.mpeda.app.dto.response.ApiResponse.success(files.size() + " documents uploaded successfully", response), HttpStatus.CREATED);
//    }
//
//    @PostMapping(value = "/{id}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
//    @Operation(
//            summary = "Upload a new version for an existing document",
//            description = "Increments the version counter (e.g. 1 -> 2), saves the old version in audit history, and updates the main document pointer. Uploader identity is extracted securely from the JWT token."
//    )
//    @ApiResponses({
//            @ApiResponse(responseCode = "200", description = "New version uploaded successfully",
//                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = DocumentResponseDto.class))),
//            @ApiResponse(responseCode = "404", description = "Active document not found with given ID"),
//            @ApiResponse(responseCode = "400", description = "File is empty or invalid"),
//            @ApiResponse(responseCode = "500", description = "Storage failure during version update")
//    })
//    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<DocumentResponseDto>> updateDocumentVersion(
//            @Parameter(description = "Document UUID", required = true)
//            @PathVariable("id") UUID id,
//
//            @Parameter(description = "New file version", required = true)
//            @RequestPart("file") MultipartFile file,
//
//            @Parameter(description = "Reason or remarks for update", example = "Annual renewal for 2026")
//            @RequestParam(value = "remarks", required = false) String remarks,
//
//            @Parameter(description = "Optional updated document number (e.g. Aadhaar/PAN). If omitted, existing document number is retained.", example = "1234-5678-9012")
//            @RequestParam(value = "documentNumber", required = false) String documentNumber) {
//
//        DocumentResponseDto response = documentService.updateDocumentVersion(id, file, remarks, documentNumber, getAuthenticatedUser());
//        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Document updated to new version successfully", response));
//    }
//
//    @GetMapping("/{id}")
//    @Operation(
//            summary = "Get document metadata by ID",
//            description = "Retrieves metadata along with freshly generated AWS S3 pre-signed URLs for inline viewing and attachment downloading. Access is restricted to the user who uploaded the document."
//    )
//    @ApiResponses({
//            @ApiResponse(responseCode = "200", description = "Document fetched successfully",
//                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = DocumentResponseDto.class))),
//            @ApiResponse(responseCode = "403", description = "Access denied: document was uploaded by another user"),
//            @ApiResponse(responseCode = "404", description = "Active document not found")
//    })
//    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<DocumentResponseDto>> getDocumentById(
//            @Parameter(description = "Document UUID", required = true)
//            @PathVariable("id") UUID id) {
//
//        DocumentResponseDto response = documentService.getDocumentById(id, getAuthenticatedUser());
//        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Document fetched successfully", response));
//    }
//
//    @GetMapping("/resource/{resourceType}/{resourceId}")
//    @Operation(
//            summary = "Get all documents for a specific resource uploaded by caller",
//            description = "Fetches all active documents linked to a resource uploaded by the authenticated user."
//    )
//    @ApiResponses({
//            @ApiResponse(responseCode = "200", description = "Documents fetched successfully",
//                    content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = DocumentResponseDto.class))))
//    })
//    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentResponseDto>>> getDocumentsByResource(
//            @Parameter(description = "Resource module type", required = true, example = "VESSEL_SERVICE")
//            @PathVariable("resourceType") ResourceType resourceType,
//
//            @Parameter(description = "Resource ID", required = true, example = "VES_1001")
//            @PathVariable("resourceId") String resourceId) {
//
//        List<DocumentResponseDto> response = documentService.getDocumentsByResource(resourceType, resourceId, getAuthenticatedUser());
//        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Documents fetched successfully", response));
//    }
//
//    @GetMapping("/{id}/versions")
//    @Operation(
//            summary = "Get version history / audit trail for a document",
//            description = "Returns complete audit trail of all historical versions uploaded for this document. Restricted to the document owner."
//    )
//    @ApiResponses({
//            @ApiResponse(responseCode = "200", description = "Version history fetched successfully",
//                    content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = DocumentVersionResponseDto.class)))),
//            @ApiResponse(responseCode = "403", description = "Access denied: document was uploaded by another user"),
//            @ApiResponse(responseCode = "404", description = "Document not found")
//    })
//    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentVersionResponseDto>>> getDocumentVersions(
//            @Parameter(description = "Document UUID", required = true)
//            @PathVariable("id") UUID id) {
//
//        List<DocumentVersionResponseDto> response = documentService.getDocumentVersions(id, getAuthenticatedUser());
//        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Document versions fetched successfully", response));
//    }
//
//    @DeleteMapping("/{id}")
//    @Operation(
//            summary = "Soft delete a document",
//            description = "Marks the document status as DELETED. Restricted to the user who uploaded the document."
//    )
//    @ApiResponses({
//            @ApiResponse(responseCode = "200", description = "Document deleted successfully"),
//            @ApiResponse(responseCode = "403", description = "Access denied: document was uploaded by another user"),
//            @ApiResponse(responseCode = "404", description = "Active document not found")
//    })
//    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<Void>> deleteDocument(
//            @Parameter(description = "Document UUID", required = true)
//            @PathVariable("id") UUID id) {
//
//        documentService.deleteDocument(id, getAuthenticatedUser());
//        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Document deleted successfully"));
//    }
//
//    @DeleteMapping("/{id}/permanent")
//    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('MPEDA_OFFICER', 'ADMIN')")
//    @Operation(
//            summary = "Permanently hard delete document and all versions (Officer/Admin only)",
//            description = "Permanently purges the document, all historical versions, their physical files from AWS S3, and records from the database. Requires MPEDA_OFFICER role."
//    )
//    @ApiResponses({
//            @ApiResponse(responseCode = "200", description = "Document and all its versions permanently deleted successfully"),
//            @ApiResponse(responseCode = "403", description = "Access denied: Requires MPEDA_OFFICER role"),
//            @ApiResponse(responseCode = "404", description = "Document not found with given ID"),
//            @ApiResponse(responseCode = "500", description = "Failure during permanent deletion from S3 or database")
//    })
//    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<Void>> hardDeleteDocument(
//            @Parameter(description = "Document UUID", required = true)
//            @PathVariable("id") UUID id) {
//
//        documentService.hardDeleteDocument(id);
//        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Document and all its versions permanently deleted successfully"));
//    }
//
//    @GetMapping("/{id}/download")
//    @Operation(
//            summary = "Stream raw document file bytes directly",
//            description = "Directly streams the raw file bytes from S3. Access restricted to the document owner."
//    )
//    @ApiResponses({
//            @ApiResponse(responseCode = "200", description = "File binary stream",
//                    content = @Content(mediaType = "application/octet-stream")),
//            @ApiResponse(responseCode = "403", description = "Access denied: document was uploaded by another user"),
//            @ApiResponse(responseCode = "404", description = "Document or version not found")
//    })
//    public ResponseEntity<InputStreamResource> downloadDocumentStream(
//            @Parameter(description = "Document UUID", required = true)
//            @PathVariable("id") UUID id,
//
//            @Parameter(description = "Optional version number. If omitted, streams the latest version.", example = "1")
//            @RequestParam(value = "version", required = false) Integer versionNumber) {
//
//        ResponseInputStream<GetObjectResponse> s3Stream = documentService.downloadDocumentStream(id, versionNumber, getAuthenticatedUser());
//        GetObjectResponse s3Metadata = s3Stream.response();
//
//        String contentType = s3Metadata.contentType() != null ? s3Metadata.contentType() : MediaType.APPLICATION_OCTET_STREAM_VALUE;
//        long contentLength = s3Metadata.contentLength() != null ? s3Metadata.contentLength() : -1;
//
//        HttpHeaders headers = new HttpHeaders();
//        headers.setContentType(MediaType.parseMediaType(contentType));
//        if (contentLength > 0) {
//            headers.setContentLength(contentLength);
//        }
//
//        return ResponseEntity.ok()
//                .headers(headers)
//                .body(new InputStreamResource(s3Stream));
//    }
//
//    private String getAuthenticatedUser() {
//        org.springframework.security.core.Authentication auth =
//                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
//        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
//            return auth.getName();
//        }
//        return "ANONYMOUS";
//    }
//
//    @GetMapping("/resource/{resourceId}")
//    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('MPEDA_OFFICER', 'ADMIN')")
//    @Operation(
//            summary = "Get all documents for a resourceId, any resource type (Officer/Admin)",
//            description = "Retrieves all active documents whose resourceId matches, across all resource types and users."
//    )
//    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentResponseDto>>> getDocumentsByResourceId(
//            @Parameter(description = "Resource ID (e.g. vessel UUID)", required = true)
//            @PathVariable("resourceId") String resourceId) {
//
//        List<DocumentResponseDto> response = documentService.getDocumentsByResourceIdForAdmin(resourceId);
//        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Documents fetched successfully", response));
//    }
//}
//

package com.mpeda.app.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.dto.request.DocumentItemUploadDto;
import com.mpeda.app.dto.request.DocumentUploadRequestDto;
import com.mpeda.app.dto.response.DocumentResponseDto;
import com.mpeda.app.dto.response.DocumentVersionResponseDto;
import com.mpeda.app.enums.ResourceType;
import com.mpeda.app.service.interfaces.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Document Management", description = "Enterprise APIs for uploading, versioning, viewing, streaming, and soft-deleting documents backed by AWS S3")
public class DocumentController {

    private final DocumentService documentService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Upload a single document",
            description = "Uploads a single file to AWS S3 with AES-256 encryption, stores metadata in the database, and initializes version 1 in history."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Document uploaded successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = DocumentResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request or file is empty"),
            @ApiResponse(responseCode = "413", description = "File size exceeds the allowed limit"),
            @ApiResponse(responseCode = "500", description = "Internal server error / S3 storage failure")
    })
    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<DocumentResponseDto>> uploadDocument(
            @Parameter(description = "File to upload", required = true)
            @RequestPart("file") MultipartFile file,

            @Parameter(description = "Calling resource/module type", required = true, example = "VESSEL_SERVICE")
            @RequestParam("resourceType") ResourceType resourceType,

            @Parameter(description = "Unique identifier of the resource (e.g. Vessel ID, User ID)", required = true, example = "VES_1001")
            @RequestParam("resourceId") String resourceId,

            @Parameter(description = "Category of document", required = true, example = "REGISTRATION_CERTIFICATE")
            @RequestParam("documentCategory") String documentCategory,

            @Parameter(description = "Optional document identification number (e.g. Aadhaar, PAN, Registration number). Saved encrypted in database.", example = "1234-5678-9012")
            @RequestParam(value = "documentNumber", required = false) String documentNumber,

            @Parameter(description = "Optional remarks or upload notes", example = "Initial registration certificate")
            @RequestParam(value = "remarks", required = false) String remarks) {

        DocumentUploadRequestDto requestDto = DocumentUploadRequestDto.builder()
                .resourceType(resourceType)
                .resourceId(resourceId)
                .documentCategory(documentCategory)
                .documentNumber(documentNumber)
                .uploadedBy(getAuthenticatedUser())
                .remarks(remarks)
                .build();

        DocumentResponseDto response = documentService.uploadDocument(file, requestDto);
        return new ResponseEntity<>(com.mpeda.app.dto.response.ApiResponse.success("Document uploaded successfully", response), HttpStatus.CREATED);
    }

    @PostMapping(value = "/upload-multiple", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Upload multiple documents with individual metadata payloads",
            description = "Accepts a list of files along with a matching JSON array of metadata payloads (one per file). Encrypts document numbers, uploads files to AWS S3 under their respective resource folders, and saves each document in DB. Automatically rolls back already-uploaded S3 files if any error occurs."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "All documents uploaded successfully",
                    content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = DocumentResponseDto.class)))),
            @ApiResponse(responseCode = "400", description = "File list is null/empty or metadata mismatch"),
            @ApiResponse(responseCode = "500", description = "Failed to upload one or more files")
    })
    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentResponseDto>>> uploadMultipleDocuments(
            @Parameter(description = "List of files to upload", required = true)
            @RequestPart("files") List<MultipartFile> files,

            @Parameter(description = "JSON array of metadata payloads matching each file in the same order. Example: [{\"resourceType\":\"USER_SERVICE\",\"resourceId\":\"USR_1001\",\"documentCategory\":\"AADHAAR_CARD\",\"documentNumber\":\"1234-5678-9012\",\"remarks\":\"Owner Aadhaar\"},{\"resourceType\":\"VESSEL_SERVICE\",\"resourceId\":\"VES_2002\",\"documentCategory\":\"REGISTRATION_CERTIFICATE\",\"documentNumber\":\"RC-998877\"}]", required = true)
            @RequestPart("metadata") String metadataJson) {

        List<DocumentItemUploadDto> metadataList;
        try {
            metadataList = objectMapper.readValue(metadataJson, new TypeReference<List<DocumentItemUploadDto>>() {});
        } catch (Exception ex) {
            log.error("Failed to parse metadata JSON in uploadMultipleDocuments: {}", ex.getMessage(), ex);
            throw new com.mpeda.app.exception.InvalidFileException("Invalid metadata JSON format: " + ex.getMessage());
        }

        List<DocumentResponseDto> response = documentService.uploadMultipleDocuments(files, metadataList, getAuthenticatedUser());
        return new ResponseEntity<>(com.mpeda.app.dto.response.ApiResponse.success(files.size() + " documents uploaded successfully", response), HttpStatus.CREATED);
    }

    @PostMapping(value = "/{id}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Upload a new version for an existing document",
            description = "Increments the version counter (e.g. 1 -> 2), saves the old version in audit history, and updates the main document pointer. Uploader identity is extracted securely from the JWT token."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "New version uploaded successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = DocumentResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Active document not found with given ID"),
            @ApiResponse(responseCode = "400", description = "File is empty or invalid"),
            @ApiResponse(responseCode = "500", description = "Storage failure during version update")
    })
    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<DocumentResponseDto>> updateDocumentVersion(
            @Parameter(description = "Document UUID", required = true)
            @PathVariable("id") UUID id,

            @Parameter(description = "New file version", required = true)
            @RequestPart("file") MultipartFile file,

            @Parameter(description = "Reason or remarks for update", example = "Annual renewal for 2026")
            @RequestParam(value = "remarks", required = false) String remarks,

            @Parameter(description = "Optional updated document number (e.g. Aadhaar/PAN). If omitted, existing document number is retained.", example = "1234-5678-9012")
            @RequestParam(value = "documentNumber", required = false) String documentNumber) {

        DocumentResponseDto response = documentService.updateDocumentVersion(id, file, remarks, documentNumber, getAuthenticatedUser());
        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Document updated to new version successfully", response));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Get document metadata by ID",
            description = "Retrieves metadata along with freshly generated AWS S3 pre-signed URLs for inline viewing and attachment downloading. Access is restricted to the user who uploaded the document."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Document fetched successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = DocumentResponseDto.class))),
            @ApiResponse(responseCode = "403", description = "Access denied: document was uploaded by another user"),
            @ApiResponse(responseCode = "404", description = "Active document not found")
    })
    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<DocumentResponseDto>> getDocumentById(
            @Parameter(description = "Document UUID", required = true)
            @PathVariable("id") UUID id) {

        DocumentResponseDto response = documentService.getDocumentById(id, getAuthenticatedUser());
        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Document fetched successfully", response));
    }

    @GetMapping("/resource/{resourceType}/{resourceId}")
    @Operation(
            summary = "Get all documents for a specific resource uploaded by caller",
            description = "Fetches all active documents linked to a resource uploaded by the authenticated user."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Documents fetched successfully",
                    content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = DocumentResponseDto.class))))
    })
    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentResponseDto>>> getDocumentsByResource(
            @Parameter(description = "Resource module type", required = true, example = "VESSEL_SERVICE")
            @PathVariable("resourceType") ResourceType resourceType,

            @Parameter(description = "Resource ID", required = true, example = "VES_1001")
            @PathVariable("resourceId") String resourceId) {

        List<DocumentResponseDto> response = documentService.getDocumentsByResource(resourceType, resourceId, getAuthenticatedUser());
        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Documents fetched successfully", response));
    }

    @GetMapping("/{id}/versions")
    @Operation(
            summary = "Get version history / audit trail for a document",
            description = "Returns complete audit trail of all historical versions uploaded for this document. Restricted to the document owner."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Version history fetched successfully",
                    content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = DocumentVersionResponseDto.class)))),
            @ApiResponse(responseCode = "403", description = "Access denied: document was uploaded by another user"),
            @ApiResponse(responseCode = "404", description = "Document not found")
    })
    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentVersionResponseDto>>> getDocumentVersions(
            @Parameter(description = "Document UUID", required = true)
            @PathVariable("id") UUID id) {

        List<DocumentVersionResponseDto> response = documentService.getDocumentVersions(id, getAuthenticatedUser());
        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Document versions fetched successfully", response));
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Soft delete a document",
            description = "Marks the document status as DELETED. Restricted to the user who uploaded the document."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Document deleted successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied: document was uploaded by another user"),
            @ApiResponse(responseCode = "404", description = "Active document not found")
    })
    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<Void>> deleteDocument(
            @Parameter(description = "Document UUID", required = true)
            @PathVariable("id") UUID id) {

        documentService.deleteDocument(id, getAuthenticatedUser());
        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Document deleted successfully"));
    }

    @DeleteMapping("/{id}/permanent")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('MPEDA_OFFICER', 'ADMIN')")
    @Operation(
            summary = "Permanently hard delete document and all versions (Officer/Admin only)",
            description = "Permanently purges the document, all historical versions, their physical files from AWS S3, and records from the database. Requires MPEDA_OFFICER role."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Document and all its versions permanently deleted successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied: Requires MPEDA_OFFICER role"),
            @ApiResponse(responseCode = "404", description = "Document not found with given ID"),
            @ApiResponse(responseCode = "500", description = "Failure during permanent deletion from S3 or database")
    })
    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<Void>> hardDeleteDocument(
            @Parameter(description = "Document UUID", required = true)
            @PathVariable("id") UUID id) {

        documentService.hardDeleteDocument(id);
        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Document and all its versions permanently deleted successfully"));
    }

    @GetMapping("/{id}/download")
    @Operation(
            summary = "Stream raw document file bytes directly",
            description = "Directly streams the raw file bytes from S3. Access restricted to the document owner."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "File binary stream",
                    content = @Content(mediaType = "application/octet-stream")),
            @ApiResponse(responseCode = "403", description = "Access denied: document was uploaded by another user"),
            @ApiResponse(responseCode = "404", description = "Document or version not found")
    })
    public ResponseEntity<InputStreamResource> downloadDocumentStream(
            @Parameter(description = "Document UUID", required = true)
            @PathVariable("id") UUID id,

            @Parameter(description = "Optional version number. If omitted, streams the latest version.", example = "1")
            @RequestParam(value = "version", required = false) Integer versionNumber) {

        ResponseInputStream<GetObjectResponse> s3Stream = documentService.downloadDocumentStream(id, versionNumber, getAuthenticatedUser());
        GetObjectResponse s3Metadata = s3Stream.response();

        String contentType = s3Metadata.contentType() != null ? s3Metadata.contentType() : MediaType.APPLICATION_OCTET_STREAM_VALUE;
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
        org.springframework.security.core.Authentication auth =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            return auth.getName();
        }
        return "ANONYMOUS";
    }

    @GetMapping("/resource/{resourceId}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'CAPTAIN')")
    @Operation(
            summary = "Get all documents for a resourceId, any resource type (Admin/Super Admin/Captain only)",
            description = "Retrieves all active documents whose resourceId matches, across all resource types and users."
    )
    public ResponseEntity<com.mpeda.app.dto.response.ApiResponse<List<DocumentResponseDto>>> getDocumentsByResourceId(
            @Parameter(description = "Resource ID (e.g. vessel UUID)", required = true)
            @PathVariable("resourceId") String resourceId) {

        List<DocumentResponseDto> response = documentService.getDocumentsByResourceIdForAdmin(resourceId);
        return ResponseEntity.ok(com.mpeda.app.dto.response.ApiResponse.success("Documents fetched successfully", response));
    }
}