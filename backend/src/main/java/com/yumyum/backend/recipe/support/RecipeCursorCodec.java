package com.yumyum.backend.recipe.support;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RecipeCursorCodec {

    private final Base64JsonCursorCodec base64JsonCursorCodec;

    // 정렬 기준값과 레시피 ID를 URL-safe Base64 커서로 변환한다.
    public String encode(RecipeCursor cursor) {
        return base64JsonCursorCodec.encode(
                cursor,
                "레시피 커서를 생성할 수 없습니다");
    }

    // 클라이언트가 전달한 커서를 레시피 조회 조건으로 복원한다.
    public RecipeCursor decode(String encodedCursor) {
        return base64JsonCursorCodec.decode(
                encodedCursor,
                RecipeCursor.class);
    }
}
