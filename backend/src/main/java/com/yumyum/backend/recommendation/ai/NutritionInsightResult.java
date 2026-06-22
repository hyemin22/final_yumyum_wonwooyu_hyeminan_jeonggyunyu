package com.yumyum.backend.recommendation.ai;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 오늘·이번주·이번달 각 1~2문장 영양 인사이트 (GMS 1회 호출로 함께 생성).
@Getter
@RequiredArgsConstructor
public class NutritionInsightResult {

    private final String daily;
    private final String weekly;
    private final String monthly;
}
