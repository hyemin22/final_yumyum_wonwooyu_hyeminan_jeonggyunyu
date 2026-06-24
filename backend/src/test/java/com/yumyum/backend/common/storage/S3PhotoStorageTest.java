package com.yumyum.backend.common.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.net.URI;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class S3PhotoStorageTest {

    private static final String BUCKET = "test-bucket";

    @Mock S3Client s3Client;
    @Mock S3Presigner s3Presigner;

    private S3PhotoStorage storage;

    @BeforeEach
    void setUp() {
        storage = new S3PhotoStorage(s3Client, s3Presigner);
        ReflectionTestUtils.setField(storage, "bucket", BUCKET);
        ReflectionTestUtils.setField(storage, "presignedUrlExpiryMinutes", 60L);
    }

    // 사진 업로드는 키 접두사 + 랜덤 UUID + 포맷별 확장자로 키를 생성해 PUT한다.
    @Test
    @DisplayName("store — 키 접두사·확장자로 S3에 업로드하고 키를 반환한다")
    void store_uploadsAndReturnsKey() {
        MockMultipartFile photo = new MockMultipartFile(
                "photo", "meal.jpg", "image/jpeg", "fake-bytes".getBytes(StandardCharsets.UTF_8));

        String key = storage.store(photo, "meals/1", "JPEG");

        assertThat(key).startsWith("meals/1/").endsWith(".jpg");

        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(captor.capture(), any(RequestBody.class));
        assertThat(captor.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(captor.getValue().key()).isEqualTo(key);
        assertThat(captor.getValue().contentType()).isEqualTo("image/jpeg");
    }

    // 텍스트 콘텐츠(AI 분석 원본 응답 등)는 호출자가 지정한 key로 그대로 PUT한다(랜덤 생성 없음).
    @Test
    @DisplayName("storeText — 지정한 key로 텍스트 콘텐츠를 S3에 저장한다")
    void storeText_uploadsToGivenKey() throws Exception {
        storage.storeText("meals/ai-raw/1.json", "{\"is_food\":true}", "application/json");

        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        ArgumentCaptor<RequestBody> bodyCaptor = ArgumentCaptor.forClass(RequestBody.class);
        verify(s3Client).putObject(requestCaptor.capture(), bodyCaptor.capture());

        assertThat(requestCaptor.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(requestCaptor.getValue().key()).isEqualTo("meals/ai-raw/1.json");
        assertThat(requestCaptor.getValue().contentType()).isEqualTo("application/json");
        assertThat(bodyCaptor.getValue().contentStreamProvider().newStream().readAllBytes())
                .isEqualTo("{\"is_food\":true}".getBytes(StandardCharsets.UTF_8));
    }

    // 삭제는 버킷·키로 DeleteObjectRequest를 구성해 호출한다.
    @Test
    @DisplayName("delete — 지정한 key를 S3에서 삭제한다")
    void delete_deletesGivenKey() {
        storage.delete("meals/1/abc.jpg");

        ArgumentCaptor<DeleteObjectRequest> captor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3Client).deleteObject(captor.capture());
        assertThat(captor.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(captor.getValue().key()).isEqualTo("meals/1/abc.jpg");
    }

    // presigned URL은 S3Presigner가 만든 URL 문자열을 그대로 반환한다.
    @Test
    @DisplayName("toUrl — presigned GET URL을 반환한다")
    void toUrl_returnsPresignedUrl() throws Exception {
        PresignedGetObjectRequest presigned = mock(PresignedGetObjectRequest.class);
        when(presigned.url()).thenReturn(new URI("https://s3.example.com/meals/1/abc.jpg?sig=...").toURL());
        when(s3Presigner.presignGetObject(any(java.util.function.Consumer.class))).thenReturn(presigned);

        String url = storage.toUrl("meals/1/abc.jpg");

        assertThat(url).isEqualTo("https://s3.example.com/meals/1/abc.jpg?sig=...");
    }

    // dev 시드/외부 전체 URL(http·https)은 S3 키가 아니므로 presign 없이 그대로 반환한다.
    // (prod의 photo_url은 항상 키라 이 분기에 도달하지 않음 — 운영 무변경)
    @Test
    @DisplayName("toUrl — 이미 절대 URL이면 presign 없이 그대로 반환한다")
    void toUrl_passesThroughAbsoluteUrl() {
        String httpsUrl = "https://picsum.photos/seed/nyam-meal-910001/640/640";
        String httpUrl = "http://example.com/x.png";

        assertThat(storage.toUrl(httpsUrl)).isEqualTo(httpsUrl);
        assertThat(storage.toUrl(httpUrl)).isEqualTo(httpUrl);

        // 절대 URL은 presign 경로를 타지 않는다.
        verifyNoInteractions(s3Presigner);
    }
}
