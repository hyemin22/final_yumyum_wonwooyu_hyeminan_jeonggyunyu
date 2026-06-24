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
import java.io.InputStream;
import java.net.URI;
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
        // 이미 절대 URL(http/https)이면 S3 키가 아니므로 presign 없이 그대로 반환한다.
        // 입력은 DB 저장값(예: meal_entry.photo_url)이며, prod에선 항상 서버 생성 S3 키
        // (meals/…, avatars/…)라 이 분기에 도달하지 않는다 — dev 시드의 외부 전체 URL
        // (https://picsum…)만 통과한다. (운영 무변경)
        //
        // 주의: 이 가드는 "저장값 = 서버 생성 키" 불변식에 의존하며 보안 경계가 아니다.
        //       사용자 입력 URL이 photo_url 등 toUrl에 도달하는 필드에 저장되는 기능이 생기면,
        //       그 URL이 그대로 클라이언트에 내려가 콘텐츠 인젝션 위험 — 쓰기 시점 검증이 필수다.
        if (key != null && (key.startsWith("http://") || key.startsWith("https://"))) {
            return key;
        }
        validateStorageConfig();
        PresignedGetObjectRequest presigned = s3Presigner.presignGetObject(r -> r
                .signatureDuration(Duration.ofMinutes(presignedUrlExpiryMinutes))
                .getObjectRequest(g -> g.bucket(bucket).key(key)));
        return presigned.url().toString();
    }

    @Override
    public byte[] fetchBytes(String key) {
        // toUrl()이 S3 키 → presigned URL, 절대 URL → 그대로 반환하므로 양쪽 모두 처리 가능
        String url = toUrl(key);
        try (InputStream in = URI.create(url).toURL().openStream()) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException("사진 바이트를 가져오지 못했습니다: " + key, e);
        }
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
