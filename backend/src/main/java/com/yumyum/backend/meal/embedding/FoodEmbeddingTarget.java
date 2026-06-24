package com.yumyum.backend.meal.embedding;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 백필 대상(임베딩이 아직 없는 음식)의 최소 정보.
@Getter
@Setter
@NoArgsConstructor
public class FoodEmbeddingTarget {
    private Long id;
    private String name;
}
