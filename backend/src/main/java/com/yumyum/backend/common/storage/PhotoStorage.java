package com.yumyum.backend.common.storage;

import org.springframework.web.multipart.MultipartFile;

public interface PhotoStorage {
    // format은 PhotoValidator가 검증한 실제 이미지 포맷("JPEG"/"PNG")이며, 키 확장자 결정에 사용된다
    String store(MultipartFile photo, String keyPrefix, String format);
    String toUrl(String key);
    void delete(String key);
}
