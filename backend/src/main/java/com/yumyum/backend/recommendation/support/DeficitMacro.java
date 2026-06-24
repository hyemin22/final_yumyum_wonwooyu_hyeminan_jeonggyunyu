package com.yumyum.backend.recommendation.support;

import lombok.Getter;

// 오늘 가장 부족한 매크로의 식별자. 레시피 매칭(RecommendationService/Mapper)은 이 enum을 사용하고,
// GMS 인사이트 입력(RecommendationKeywordService)은 DeficitKeywordResolver#resolve()가 반환하는
// keyword(한글 텍스트)를 그대로 사용한다.
@Getter
public enum DeficitMacro {
    CARB("탄수"),
    PROTEIN("고단백"),
    FAT("지방");

    private final String keyword;

    DeficitMacro(String keyword) {
        this.keyword = keyword;
    }
}
