package com.yumyum.backend.common.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class S3PhotoStorage implements PhotoStorage {

    private static final Map<String, String> FORMAT_TO_EXTENSION = Map.of(
            "JPEG", ".jpg",
            "PNG", ".png"
    );

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Value("${aws.s3.bucket}")
    private String bucket;

    @Value("${aws.s3.presigned-url-expiry-minutes}")
    private long presignedUrlExpiryMinutes;

    @Override
    public String store(MultipartFile photo, String keyPrefix, String format) {
        validateStorageConfig();
        String key = keyPrefix + "/" + UUID.randomUUID() + extension(format);
        try {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .contentType(photo.getContentType())
                            .contentLength(photo.getSize())
                            .build(),
                    RequestBody.fromInputStream(photo.getInputStream(), photo.getSize())
            );
        } catch (IOException e) {
            throw new IllegalStateException("S3 업로드 중 파일 읽기 실패", e);
        }
        return key;
    }

    @Override
    public void storeText(String key, String content, String contentType) {
        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(key)
                        .contentType(contentType)
                        .build(),
                RequestBody.fromString(content, StandardCharsets.UTF_8)
        );
    }

    @Override
    public void delete(String key) {
        validateStorageConfig();
        s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
    }

    @Override
    public String toUrl(String key) {
        validateStorageConfig();
        PresignedGetObjectRequest presigned = s3Presigner.presignGetObject(r -> r
                .signatureDuration(Duration.ofMinutes(presignedUrlExpiryMinutes))
                .getObjectRequest(g -> g.bucket(bucket).key(key)));
        return presigned.url().toString();
    }

    private void validateStorageConfig() {
        if (!StringUtils.hasText(bucket)) {
            throw new IllegalStateException("AWS S3 bucket is not configured. Check AWS_S3_BUCKET.");
        }
        if (presignedUrlExpiryMinutes <= 0) {
            throw new IllegalStateException("AWS S3 presigned URL expiry must be greater than 0 minutes.");
        }
    }

    private String extension(String format) {
        return FORMAT_TO_EXTENSION.getOrDefault(format, ".jpg");
    }
}
