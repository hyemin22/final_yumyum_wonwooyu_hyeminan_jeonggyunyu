package com.yumyum.backend.recommendation.support;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 추천 목록은 항상 저장 많은순(popular) 고정 정렬이라 RecipeCursor보다 단순하다.
// fallback·keyword는 1페이지에서 결정한 조회 모드(키워드 매칭/인기 폴백)와 그 키워드를
// 다음 페이지까지 그대로 유지하기 위한 값이다(페이지마다 부족 매크로를 재산정하면 정렬 기준이
// 페이지 중간에 바뀌어 keyset pagination이 깨진다).
@Getter
@Setter
@NoArgsConstructor
public class RecommendationCursor {

    private Integer saveCount;
    private Long id;
    private boolean fallback;
    private String keyword;
}
