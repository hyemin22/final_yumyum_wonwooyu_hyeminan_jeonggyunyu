package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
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
}
