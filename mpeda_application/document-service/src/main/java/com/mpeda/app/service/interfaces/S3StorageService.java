package com.mpeda.app.service.interfaces;

import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

import java.time.Duration;

public interface S3StorageService {

    PutObjectResponse uploadFile(MultipartFile file, String objectKey);

    String generatePresignedViewUrl(String objectKey, Duration duration);

    String generatePresignedDownloadUrl(String objectKey, String originalFileName, Duration duration);

    ResponseInputStream<GetObjectResponse> downloadFileStream(String objectKey, String s3VersionId);

    void deleteFile(String objectKey);

    void deleteFileVersion(String objectKey, String s3VersionId);
}
