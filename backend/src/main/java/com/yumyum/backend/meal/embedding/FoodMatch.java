package com.yumyum.backend.meal.embedding;

// 인덱스 검색 결과 한 건: 매칭된 food.id와 코사인 유사도 점수.
public record FoodMatch(long foodId, double score) {
}
