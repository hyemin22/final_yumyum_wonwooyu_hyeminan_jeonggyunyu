package com.yumyum.backend.meal.support;

import com.yumyum.backend.recipe.support.Base64JsonCursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MealPhotoCursorCodec {

    private final Base64JsonCursorCodec base64JsonCursorCodec;

    // 내 사진 목록 커서를 URL-safe Base64 문자열로 변환한다.
    public String encode(MealPhotoCursor cursor) {
        return base64JsonCursorCodec.encode(
                cursor,
                "내 사진 목록 커서를 생성할 수 없습니다");
    }

    // 클라이언트가 전달한 내 사진 목록 커서를 조회 조건으로 복원한다.
    public MealPhotoCursor decode(String encodedCursor) {
        return base64JsonCursorCodec.decode(
                encodedCursor,
                MealPhotoCursor.class);
    }
}
