package com.yumyum.backend.recommendation.query;

import com.yumyum.backend.recommendation.support.RecommendationCursor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Getter
@RequiredArgsConstructor
public class RecommendationQuery {

    // 부족 매크로에서 도출한 키워드. null이면 키워드 매칭 없이 인기순으로만 조회한다(폴백 모드).
    private final String keyword;
    private final List<Long> excludeRecipeIds;
    private final Integer maxMinutes;
    private final String difficulty;
    private final RecommendationCursor cursor;
    private final int limit;
}
