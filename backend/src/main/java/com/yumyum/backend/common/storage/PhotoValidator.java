package com.yumyum.backend.common.storage;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Map;

@Component
public class PhotoValidator {

    // image/webp는 ImageIO에 디코더가 등록돼 있지 않아 제외 (등록 시 항상 INVALID_INPUT으로 거부됨)
    private static final Map<String, String> CONTENT_TYPE_TO_FORMAT = Map.of(
            "image/jpeg", "JPEG",
            "image/png", "PNG"
    );
    private static final long MAX_SIZE_BYTES = 10L * 1024 * 1024;

    // 클라이언트가 보낸 Content-Type·파일명은 신뢰하지 않고, 실제 디코딩된 이미지 포맷이 선언한 Content-Type과 일치하는지 확인한다
    public void validate(MultipartFile photo) {
        if (photo == null || photo.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        if (photo.getSize() > MAX_SIZE_BYTES) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        String contentType = photo.getContentType();
        String expectedFormat = contentType == null ? null : CONTENT_TYPE_TO_FORMAT.get(contentType.toLowerCase());
        if (expectedFormat == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        try (ImageInputStream iis = ImageIO.createImageInputStream(photo.getInputStream())) {
            if (iis == null) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }
            String actualFormat = readers.next().getFormatName().toUpperCase();
            if (!expectedFormat.equals(actualFormat)) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }
}
