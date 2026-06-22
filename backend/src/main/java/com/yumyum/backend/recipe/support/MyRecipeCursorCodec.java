package com.yumyum.backend.recipe.support;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MyRecipeCursorCodec {

    private final Base64JsonCursorCodec base64JsonCursorCodec;

    // 내 영상 목록 커서를 URL-safe Base64 문자열로 변환한다.
    public String encode(MyRecipeCursor cursor) {
        return base64JsonCursorCodec.encode(
                cursor,
                "내 영상 목록 커서를 생성할 수 없습니다");
    }

    // 클라이언트가 전달한 내 영상 목록 커서를 조회 조건으로 복원한다.
    public MyRecipeCursor decode(String encodedCursor) {
        return base64JsonCursorCodec.decode(
                encodedCursor,
                MyRecipeCursor.class);
    }
}
