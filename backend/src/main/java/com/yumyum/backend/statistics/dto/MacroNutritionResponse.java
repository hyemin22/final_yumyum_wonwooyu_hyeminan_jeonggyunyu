package com.yumyum.backend.statistics.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

@Getter
public class MacroNutritionResponse {

    private final float grams;

    @JsonProperty("actual_pct")
    private final float actualPct;

    @JsonProperty("target_pct")
    private final Integer targetPct;

    // 영양소의 섭취량과 실제·목표 비율을 응답 값으로 구성한다.
    public MacroNutritionResponse(
            float grams,
            float actualPct,
            Integer targetPct) {
        this.grams = grams;
        this.actualPct = actualPct;
        this.targetPct = targetPct;
    }
}
