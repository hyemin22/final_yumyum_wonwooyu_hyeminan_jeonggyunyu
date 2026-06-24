package com.yumyum.backend.recommendation.query;

import com.yumyum.backend.recommendation.support.RecommendationCursor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Getter
@RequiredArgsConstructor
public class RecommendationQuery {

    // 가장 부족한 매크로(DeficitMacro enum name). null이면 매크로 매칭 없이 인기순으로만 조회한다(폴백 모드).
    private final String macro;
    private final List<Long> excludeRecipeIds;
    private final Integer maxMinutes;
    private final String difficulty;
    // 정렬 기준(latest|popular|shortest). 매퍼의 동적 ORDER BY·커서 조건이 이 값으로 분기한다.
    private final String sort;
    private final RecommendationCursor cursor;
    private final int limit;
}
