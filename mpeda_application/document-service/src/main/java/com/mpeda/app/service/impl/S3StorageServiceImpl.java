package com.mpeda.app.service.impl;

import com.mpeda.app.exception.FileStorageException;
import com.mpeda.app.service.interfaces.S3StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.IOException;
import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class S3StorageServiceImpl implements S3StorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Override
    public PutObjectResponse uploadFile(MultipartFile file, String objectKey) {
        log.info("Uploading file to S3. Bucket: {}, Key: {}", bucketName, objectKey);
        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .contentType(file.getContentType())
                    .contentLength(file.getSize())
                    .serverSideEncryption(ServerSideEncryption.AES256)
                    .build();

            return s3Client.putObject(putObjectRequest,
                    RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        } catch (IOException | S3Exception ex) {
            log.error("Failed to upload file to S3: {}", ex.getMessage(), ex);
            throw new FileStorageException("Failed to upload file to S3: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String generatePresignedViewUrl(String objectKey, Duration duration) {
        log.info("Generating view presigned URL for key: {}", objectKey);
        try {
            Duration validity = (duration != null) ? duration : Duration.ofMinutes(15);

            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .responseContentDisposition("inline")
                    .build();

            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(validity)
                    .getObjectRequest(getObjectRequest)
                    .build();

            return s3Presigner.presignGetObject(presignRequest).url().toString();
        } catch (S3Exception ex) {
            log.error("Failed to generate presigned view URL: {}", ex.getMessage(), ex);
            throw new FileStorageException("Failed to generate view URL: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String generatePresignedDownloadUrl(String objectKey, String originalFileName, Duration duration) {
        log.info("Generating download presigned URL for key: {}", objectKey);
        try {
            Duration validity = (duration != null) ? duration : Duration.ofMinutes(15);
            String safeFileName = (originalFileName != null && !originalFileName.isBlank()) ? originalFileName : "downloaded-file";
            String contentDisposition = "attachment; filename=\"" + safeFileName + "\"";

            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .responseContentDisposition(contentDisposition)
                    .build();

            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(validity)
                    .getObjectRequest(getObjectRequest)
                    .build();

            return s3Presigner.presignGetObject(presignRequest).url().toString();
        } catch (S3Exception ex) {
            log.error("Failed to generate presigned download URL: {}", ex.getMessage(), ex);
            throw new FileStorageException("Failed to generate download URL: " + ex.getMessage(), ex);
        }
    }

    @Override
    public ResponseInputStream<GetObjectResponse> downloadFileStream(String objectKey, String s3VersionId) {
        log.info("Downloading file stream from S3. Key: {}, VersionId: {}", objectKey, s3VersionId);
        try {
            GetObjectRequest.Builder builder = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey);

            if (s3VersionId != null && !s3VersionId.isBlank()) {
                builder.versionId(s3VersionId);
            }

            return s3Client.getObject(builder.build());
        } catch (S3Exception ex) {
            log.error("Failed to download file stream from S3: {}", ex.getMessage(), ex);
            throw new FileStorageException("Failed to download file stream from S3: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteFile(String objectKey) {
        deleteFileVersion(objectKey, null);
    }

    @Override
    public void deleteFileVersion(String objectKey, String s3VersionId) {
        log.info("Deleting file from S3. Key: {}, VersionId: {}", objectKey, s3VersionId);
        try {
            DeleteObjectRequest.Builder builder = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey);

            if (s3VersionId != null && !s3VersionId.isBlank()) {
                builder.versionId(s3VersionId);
            }

            s3Client.deleteObject(builder.build());
        } catch (S3Exception ex) {
            log.error("Failed to delete file from S3: {}", ex.getMessage(), ex);
            throw new FileStorageException("Failed to delete file from S3: " + ex.getMessage(), ex);
        }
    }
}
