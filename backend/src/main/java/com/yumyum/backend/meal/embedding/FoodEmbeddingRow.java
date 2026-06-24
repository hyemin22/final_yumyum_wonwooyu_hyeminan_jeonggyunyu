package com.yumyum.backend.meal.embedding;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// food_embedding 적재용 행. embedding은 JSON 배열 문자열("[0.1,...]") 그대로 받아 Java에서 파싱한다.
@Getter
@Setter
@NoArgsConstructor
public class FoodEmbeddingRow {
    private Long foodId;
    private String embedding;
}
