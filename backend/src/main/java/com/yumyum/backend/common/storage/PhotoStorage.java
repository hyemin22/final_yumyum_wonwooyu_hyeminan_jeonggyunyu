package com.yumyum.backend.common.storage;

import org.springframework.web.multipart.MultipartFile;

public interface PhotoStorage {
    // format은 PhotoValidator가 검증한 실제 이미지 포맷("JPEG"/"PNG")이며, 키 확장자 결정에 사용된다
    String store(MultipartFile photo, String keyPrefix, String format);
    String toUrl(String key);
    void delete(String key);

    // 텍스트 콘텐츠(AI 분석 원본 응답 등)를 지정한 key로 저장한다. key는 호출자가 직접 지정한다(랜덤 생성 없음).
    void storeText(String key, String content, String contentType);

    /**
     * 사진 원본 바이트를 서버 사이드로 가져온다 — same-origin 프록시 엔드포인트용.
     * key가 S3 키이면 presign 후 서버에서 직접 읽고, 절대 URL이면 HTTP로 직접 읽는다.
     * IOException은 IllegalStateException으로 감싸 전파한다.
     */
    byte[] fetchBytes(String key);
}
