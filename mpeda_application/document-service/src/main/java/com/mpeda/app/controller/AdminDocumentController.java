package com.mpeda.app.controller;

import com.mpeda.app.dto.request.DocumentFilterRequestDto;
import com.mpeda.app.dto.response.ApiResponse;
import com.mpeda.app.dto.response.DocumentResponseDto;
import com.mpeda.app.dto.response.DocumentVersionResponseDto;
import com.mpeda.app.enums.ResourceType;
import com.mpeda.app.service.interfaces.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/admin/documents")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('MPEDA_OFFICER', 'ADMIN')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Admin Document Operations (Officers Only)", description = "Privileged operations reserved for MPEDA_OFFICER and ADMIN roles. Bypasses ownership checks for inspection, verification, and purging.")
public class AdminDocumentController {

        private final DocumentService documentService;

        @GetMapping("/{id}")
        @Operation(summary = "Get any document metadata [🔒 MPEDA_OFFICER, ADMIN]", description = "**Required Roles:** MPEDA_OFFICER or ADMIN\n\nRetrieves metadata and pre-signed S3 URLs for any document in the system regardless of who uploaded it.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Document fetched successfully (wrapped in ApiResponse<DocumentResponseDto>)"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied: Requires MPEDA_OFFICER or ADMIN role"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document not found")
        })
        public ResponseEntity<ApiResponse<DocumentResponseDto>> getDocumentById(
                        @Parameter(description = "Document UUID", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {

                DocumentResponseDto response = documentService.getDocumentByIdForAdmin(id);
                return ResponseEntity.ok(ApiResponse.success("Document fetched successfully", response));
        }

        @GetMapping("/resource/{resourceType}/{resourceId}")
        @Operation(summary = "Get all documents for a resource [🔒 MPEDA_OFFICER, ADMIN]", description = "**Required Roles:** MPEDA_OFFICER or ADMIN\n\nRetrieves all active documents uploaded for a specific resource across all users.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Documents fetched successfully (wrapped in ApiResponse<List<DocumentResponseDto>>)"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Bad Request: Invalid resourceType enum value"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied: Requires MPEDA_OFFICER or ADMIN role")
        })
        public ResponseEntity<ApiResponse<List<DocumentResponseDto>>> getDocumentsByResource(
                        @Parameter(description = "Resource module type (Allowed: IDENTITY_SERVICE, VESSEL_SERVICE, CATCH_SERVICE, LOGISTICS_SERVICE, MASTER_DATA_SERVICE)", required = true, example = "VESSEL_SERVICE") @PathVariable("resourceType") ResourceType resourceType,

                        @Parameter(description = "Resource ID (e.g. Vessel ID, User ID)", required = true, example = "VES_1001") @PathVariable("resourceId") String resourceId) {

                List<DocumentResponseDto> response = documentService.getDocumentsByResourceForAdmin(resourceType,
                                resourceId);
                return ResponseEntity.ok(ApiResponse.success("Documents fetched successfully", response));
        }

        @PostMapping({ "/resource/filter" })
        @Operation(summary = "Get documents for a resource with optional category filter [🔒 MPEDA_OFFICER, ADMIN]", description = "**Required Roles:** MPEDA_OFFICER or ADMIN\n\nRetrieves active documents for a resource across all users via JSON payload. `resourceType` and `resourceId` are mandatory; `documentCategory` is optional. If category is omitted, returns all active documents for the resource.")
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
                                                                        summary = "Fetch all active documents for a resource without category filter",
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
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Documents fetched successfully (wrapped in ApiResponse<List<DocumentResponseDto>>)"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed: missing or invalid resourceType or resourceId"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied: Requires MPEDA_OFFICER or ADMIN role")
        })
        public ResponseEntity<ApiResponse<List<DocumentResponseDto>>> getDocumentsByResourceFilter(
                        @Valid @RequestBody DocumentFilterRequestDto filterDto) {

                List<DocumentResponseDto> response = documentService.getDocumentsByResourceFilterForAdmin(filterDto);
                return ResponseEntity.ok(ApiResponse.success("Documents fetched successfully", response));
        }

        @GetMapping("/{id}/versions")
        @Operation(summary = "Get complete version history [🔒 MPEDA_OFFICER, ADMIN]", description = "**Required Roles:** MPEDA_OFFICER or ADMIN\n\nRetrieves all historical versions of any document for audit and compliance inspection.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Version history fetched successfully (wrapped in ApiResponse<List<DocumentVersionResponseDto>>)"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied: Requires MPEDA_OFFICER or ADMIN role"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document not found")
        })
        public ResponseEntity<ApiResponse<List<DocumentVersionResponseDto>>> getDocumentVersions(
                        @Parameter(description = "Document UUID", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {

                List<DocumentVersionResponseDto> response = documentService.getDocumentVersionsForAdmin(id);
                return ResponseEntity.ok(ApiResponse.success("Document versions fetched successfully", response));
        }

        @GetMapping("/{id}/download")
        @Operation(summary = "Stream raw document file bytes [🔒 MPEDA_OFFICER, ADMIN]", description = "**Required Roles:** MPEDA_OFFICER or ADMIN\n\nDirectly streams raw file bytes of any document or historical version from S3.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "File binary stream", content = @Content(mediaType = "application/octet-stream")),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied: Requires MPEDA_OFFICER or ADMIN role"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document or version not found")
        })
        public ResponseEntity<InputStreamResource> downloadDocumentStream(
                        @Parameter(description = "Document UUID", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id,

                        @Parameter(description = "[OPTIONAL] Version number. If omitted, streams the latest version.", example = "1") @RequestParam(value = "version", required = false) Integer versionNumber) {

                ResponseInputStream<GetObjectResponse> s3Stream = documentService.downloadDocumentStreamForAdmin(id,
                                versionNumber);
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

        @DeleteMapping("/{id}/permanent")
        @Operation(summary = "Permanently hard delete document and all versions [🔒 MPEDA_OFFICER, ADMIN]", description = "**Required Roles:** MPEDA_OFFICER or ADMIN\n\nPermanently purges the document, all historical versions, their physical files from AWS S3, and records from the database.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Document and all its versions permanently deleted successfully (wrapped in ApiResponse<Void>)"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized: Missing or invalid JWT token"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied: Requires MPEDA_OFFICER or ADMIN role"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document not found with given ID"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500", description = "Failure during permanent deletion from S3 or database")
        })
        public ResponseEntity<ApiResponse<Void>> hardDeleteDocument(
                        @Parameter(description = "Document UUID", required = true, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {

                documentService.hardDeleteDocument(id);
                return ResponseEntity.ok(
                                ApiResponse.success("Document and all its versions permanently deleted successfully"));
        }
}
