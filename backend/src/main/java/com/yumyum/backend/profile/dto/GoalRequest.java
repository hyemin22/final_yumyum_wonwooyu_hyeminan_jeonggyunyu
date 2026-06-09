package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "목표 설정 요청 (탄단지 비율 합계 = 100, 각 항목 ≤ 100)")
public class GoalRequest {

    @NotNull
    @Positive
    @JsonProperty("target_kcal")
    @Schema(description = "일일 목표 칼로리 (kcal)", example = "2000")
    private Integer targetKcal;

    @NotNull
    @Positive
    @JsonProperty("macro_carb_pct")
    @Schema(description = "탄수화물 비율 (%)", example = "50")
    private Integer macroCarbPct;

    @NotNull
    @Positive
    @JsonProperty("macro_protein_pct")
    @Schema(description = "단백질 비율 (%)", example = "30")
    private Integer macroProteinPct;

    @NotNull
    @Positive
    @JsonProperty("macro_fat_pct")
    @Schema(description = "지방 비율 (%)", example = "20")
    private Integer macroFatPct;

    @AssertTrue(message = "탄단지 비율은 각각 100 이하이며 합이 100이어야 합니다")
    @JsonIgnore
    private boolean isMacroPercentageValid() {
        return macroCarbPct != null && macroProteinPct != null && macroFatPct != null
                && macroCarbPct <= 100 && macroProteinPct <= 100 && macroFatPct <= 100
                && macroCarbPct + macroProteinPct + macroFatPct == 100;
    }
}
