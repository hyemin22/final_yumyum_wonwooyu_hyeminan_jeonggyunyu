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
    // 약 30MP(예: 6000x5000). 압축률이 높은 PNG는 파일 크기가 작아도 디코딩 시 픽셀 수에 비례한 메모리를 사용하므로 디코딩 전에 제한한다.
    private static final long MAX_PIXELS = 30_000_000L;

    // 클라이언트가 보낸 Content-Type·파일명은 신뢰하지 않고, 실제 디코딩된 이미지 포맷이 선언한 Content-Type과 일치하는지 확인한다.
    // 검증된 실제 포맷("JPEG"/"PNG")을 반환해 저장 단계가 이를 기준으로 키 확장자를 정하도록 한다.
    public String validate(MultipartFile photo) {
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
            ImageReader reader = readers.next();
            try {
                String actualFormat = reader.getFormatName().toUpperCase();
                if (!expectedFormat.equals(actualFormat)) {
                    throw new BusinessException(ErrorCode.INVALID_INPUT);
                }
                reader.setInput(iis);
                // 디코딩 전 해상도를 확인해, 파일 크기는 작아도 픽셀 수가 과도해 디코딩 시 OOM을 유발하는 이미지를 거부한다
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                if (pixels > MAX_PIXELS) {
                    throw new BusinessException(ErrorCode.INVALID_INPUT);
                }
                // 헤더만으로는 본문이 잘린 파일을 걸러내지 못하므로 실제 디코딩까지 수행한다
                reader.read(0);
                return actualFormat;
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }
}
