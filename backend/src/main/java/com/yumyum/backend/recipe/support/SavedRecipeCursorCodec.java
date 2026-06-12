package com.yumyum.backend.recipe.support;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SavedRecipeCursorCodec {

    private final Base64JsonCursorCodec base64JsonCursorCodec;

    // 저장 목록의 정렬 기준값을 URL-safe Base64 커서로 변환한다.
    public String encode(SavedRecipeCursor cursor) {
        return base64JsonCursorCodec.encode(
                cursor,
                "저장 목록 커서를 생성할 수 없습니다");
    }

    // 클라이언트가 전달한 저장 목록 커서를 조회 조건으로 복원한다.
    public SavedRecipeCursor decode(String encodedCursor) {
        return base64JsonCursorCodec.decode(
                encodedCursor,
                SavedRecipeCursor.class);
    }
}
