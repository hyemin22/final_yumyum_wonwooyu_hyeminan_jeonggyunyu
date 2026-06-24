package com.yumyum.backend.recommendation.dto;

import lombok.Getter;

// 주간 영양 밸런스 한 항목 — 영양소명, 목표 대비 달성률(%), 상태(부족/보통/충분).
@Getter
public class NutritionBalanceItem {

    private final String label;
    private final int percent;   // 목표 대비 달성률(정수, 100 초과 가능 — FE 막대는 100%에서 clamp)
    private final String status; // 부족 | 보통 | 충분

    public NutritionBalanceItem(String label, int percent, String status) {
        this.label = label;
        this.percent = percent;
        this.status = status;
    }
}
