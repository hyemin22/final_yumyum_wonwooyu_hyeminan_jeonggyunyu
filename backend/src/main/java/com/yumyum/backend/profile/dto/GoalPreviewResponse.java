package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

@Getter
public class GoalPreviewResponse {

    @JsonProperty("target_kcal")
    private final int targetKcal;

    @JsonProperty("macro_carb_pct")
    private final int macroCarbPct;

    @JsonProperty("macro_protein_pct")
    private final int macroProteinPct;

    @JsonProperty("macro_fat_pct")
    private final int macroFatPct;

    @JsonProperty("macro_carb_g")
    private final int macroCarbG;

    @JsonProperty("macro_protein_g")
    private final int macroProteinG;

    @JsonProperty("macro_fat_g")
    private final int macroFatG;

    public GoalPreviewResponse(int targetKcal, int macroCarbPct, int macroProteinPct, int macroFatPct) {
        this.targetKcal = targetKcal;
        this.macroCarbPct = macroCarbPct;
        this.macroProteinPct = macroProteinPct;
        this.macroFatPct = macroFatPct;
        this.macroCarbG = (int) (targetKcal * macroCarbPct / 100.0 / 4);
        this.macroProteinG = (int) (targetKcal * macroProteinPct / 100.0 / 4);
        this.macroFatG = (int) (targetKcal * macroFatPct / 100.0 / 9);
    }
}
