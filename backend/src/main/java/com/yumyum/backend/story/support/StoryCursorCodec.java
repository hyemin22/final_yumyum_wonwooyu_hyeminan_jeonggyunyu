package com.yumyum.backend.story.support;

import com.yumyum.backend.recipe.support.Base64JsonCursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StoryCursorCodec {

    private final Base64JsonCursorCodec base64JsonCursorCodec;

    // 마지막 스토리 ID를 URL-safe Base64 커서로 변환한다.
    public String encode(StoryCursor cursor) {
        return base64JsonCursorCodec.encode(
                cursor,
                "스토리 목록 커서를 생성할 수 없습니다");
    }

    // 클라이언트가 전달한 스토리 목록 커서를 조회 조건으로 복원한다.
    public StoryCursor decode(String encodedCursor) {
        return base64JsonCursorCodec.decode(
                encodedCursor,
                StoryCursor.class);
    }
}
