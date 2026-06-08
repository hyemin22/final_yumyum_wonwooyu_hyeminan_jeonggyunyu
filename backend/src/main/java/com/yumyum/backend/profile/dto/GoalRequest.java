package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class GoalRequest {

    @NotNull
    @Positive
    @JsonProperty("target_kcal")
    private Integer targetKcal;

    @NotNull
    @Positive
    @JsonProperty("macro_carb_pct")
    private Integer macroCarbPct;

    @NotNull
    @Positive
    @JsonProperty("macro_protein_pct")
    private Integer macroProteinPct;

    @NotNull
    @Positive
    @JsonProperty("macro_fat_pct")
    private Integer macroFatPct;

    @AssertTrue(message = "탄단지 비율은 각각 100 이하이며 합이 100이어야 합니다")
    @JsonIgnore
    private boolean isMacroPercentageValid() {
        return macroCarbPct != null && macroProteinPct != null && macroFatPct != null
                && macroCarbPct <= 100 && macroProteinPct <= 100 && macroFatPct <= 100
                && macroCarbPct + macroProteinPct + macroFatPct == 100;
    }
}
