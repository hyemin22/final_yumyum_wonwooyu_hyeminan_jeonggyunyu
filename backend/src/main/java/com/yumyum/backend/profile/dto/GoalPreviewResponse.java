package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;

@Getter
@Schema(description = "추천 목표 미리보기 응답 (저장되지 않음)")
public class GoalPreviewResponse {

    @JsonProperty("target_kcal")
    @Schema(description = "권장 일일 칼로리 (kcal)", example = "2000")
    private final int targetKcal;

    @JsonProperty("macro_carb_pct")
    @Schema(description = "탄수화물 비율 (%)", example = "50")
    private final int macroCarbPct;

    @JsonProperty("macro_protein_pct")
    @Schema(description = "단백질 비율 (%)", example = "30")
    private final int macroProteinPct;

    @JsonProperty("macro_fat_pct")
    @Schema(description = "지방 비율 (%)", example = "20")
    private final int macroFatPct;

    @JsonProperty("macro_carb_g")
    @Schema(description = "탄수화물 절대량 (g)", example = "250")
    private final int macroCarbG;

    @JsonProperty("macro_protein_g")
    @Schema(description = "단백질 절대량 (g)", example = "150")
    private final int macroProteinG;

    @JsonProperty("macro_fat_g")
    @Schema(description = "지방 절대량 (g)", example = "44")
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
