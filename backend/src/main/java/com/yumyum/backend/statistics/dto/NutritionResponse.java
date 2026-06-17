package com.yumyum.backend.statistics.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.auth.domain.User;
import lombok.Getter;

@Getter
public class NutritionResponse {

    @JsonProperty("kcal_total")
    private final int kcalTotal;

    private final MacroNutritionResponse carb;
    private final MacroNutritionResponse protein;
    private final MacroNutritionResponse fat;

    // 합계와 현재 사용자 목표를 이용해 영양 응답을 구성한다.
    public NutritionResponse(
            int kcalTotal,
            float carbG,
            float proteinG,
            float fatG,
            User user) {
        this.kcalTotal = kcalTotal;

        float carbKcal = round(carbG * 4);
        float proteinKcal = round(proteinG * 4);
        float fatKcal = round(fatG * 9);
        float macroKcalTotal = carbKcal + proteinKcal + fatKcal;

        this.carb = createMacro(
                carbG, carbKcal, macroKcalTotal,
                user == null ? null : user.getMacroCarbPct());
        this.protein = createMacro(
                proteinG, proteinKcal, macroKcalTotal,
                user == null ? null : user.getMacroProteinPct());
        this.fat = createMacro(
                fatG, fatKcal, macroKcalTotal,
                user == null ? null : user.getMacroFatPct());
    }

    // 영양소별 섭취량과 환산 열량 비율을 구성한다.
    private MacroNutritionResponse createMacro(
            float grams,
            float kcal,
            float macroKcalTotal,
            Integer targetPct) {
        float actualPct = macroKcalTotal == 0
                ? 0
                : round(kcal * 100 / macroKcalTotal);
        return new MacroNutritionResponse(
                round(grams), actualPct, targetPct);
    }

    // 응답 숫자를 소수점 첫째 자리로 반올림한다.
    private float round(float value) {
        return Math.round(value * 10) / 10.0f;
    }
}
