package com.yumyum.backend.common.storage;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PhotoValidatorTest {

    private final PhotoValidator validator = new PhotoValidator();

    @Test
    @DisplayName("정상 JPEG 이미지는 통과하고 실제 포맷을 반환")
    void validate_정상JPEG이미지() throws IOException {
        MockMultipartFile photo = new MockMultipartFile("photo", "meal.jpg", "image/jpeg", jpegBytes());

        assertThat(validator.validate(photo)).isEqualTo("JPEG");
    }

    @Test
    @DisplayName("정상 PNG 이미지는 통과하고 실제 포맷을 반환")
    void validate_정상PNG이미지() throws IOException {
        MockMultipartFile photo = new MockMultipartFile("photo", "meal.png", "image/png", pngBytes());

        assertThat(validator.validate(photo)).isEqualTo("PNG");
    }

    @Test
    @DisplayName("빈 파일은 거부")
    void validate_빈파일_거부() {
        MockMultipartFile photo = new MockMultipartFile("photo", "empty.jpg", "image/jpeg", new byte[0]);

        assertThatThrownBy(() -> validator.validate(photo))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    @DisplayName("허용되지 않은 Content-Type은 거부")
    void validate_허용되지않은타입_거부() throws IOException {
        MockMultipartFile photo = new MockMultipartFile("photo", "page.html", "text/html", pngBytes());

        assertThatThrownBy(() -> validator.validate(photo))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    @DisplayName("Content-Type은 image지만 실제 이미지로 디코딩되지 않으면 거부")
    void validate_이미지가아닌내용물_거부() {
        MockMultipartFile photo = new MockMultipartFile("photo", "fake.jpg", "image/jpeg", "<script>alert(1)</script>".getBytes());

        assertThatThrownBy(() -> validator.validate(photo))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    @DisplayName("선언한 Content-Type과 실제 이미지 포맷이 다르면 거부")
    void validate_포맷불일치_거부() throws IOException {
        MockMultipartFile photo = new MockMultipartFile("photo", "meal.jpg", "image/jpeg", pngBytes());

        assertThatThrownBy(() -> validator.validate(photo))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    @DisplayName("헤더는 정상이지만 본문이 잘린 이미지는 거부")
    void validate_손상된이미지_거부() throws IOException {
        byte[] full = pngBytes();
        byte[] truncated = Arrays.copyOf(full, full.length / 2);
        MockMultipartFile photo = new MockMultipartFile("photo", "meal.png", "image/png", truncated);

        assertThatThrownBy(() -> validator.validate(photo))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    @DisplayName("크기 제한 초과 시 거부")
    void validate_크기초과_거부() {
        MockMultipartFile photo = new MockMultipartFile("photo", "huge.jpg", "image/jpeg", new byte[(int) (10L * 1024 * 1024 + 1)]);

        assertThatThrownBy(() -> validator.validate(photo))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    private byte[] pngBytes() throws IOException {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private byte[] jpegBytes() throws IOException {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", out);
        return out.toByteArray();
    }
}
