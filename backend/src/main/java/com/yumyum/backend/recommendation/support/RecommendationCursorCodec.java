package com.yumyum.backend.recommendation.support;

import com.yumyum.backend.recipe.support.Base64JsonCursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RecommendationCursorCodec {

    private final Base64JsonCursorCodec base64JsonCursorCodec;

    // 정렬 기준값과 폴백 모드를 URL-safe Base64 커서로 변환한다.
    public String encode(RecommendationCursor cursor) {
        return base64JsonCursorCodec.encode(
                cursor,
                "추천 목록 커서를 생성할 수 없습니다");
    }

    // 클라이언트가 전달한 커서를 추천 조회 조건으로 복원한다.
    public RecommendationCursor decode(String encodedCursor) {
        return base64JsonCursorCodec.decode(
                encodedCursor,
                RecommendationCursor.class);
    }
}
