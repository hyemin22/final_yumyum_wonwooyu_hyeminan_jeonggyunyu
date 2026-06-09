package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.auth.domain.User;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;

@Getter
@Schema(description = "프로필 응답")
public class ProfileResponse {

    @Schema(description = "유저 ID")
    private final Long id;

    @Schema(description = "닉네임", example = "냠냠이")
    private final String nickname;

    @JsonProperty("avatar_url")
    @Schema(description = "프로필 사진 URL", example = "https://cdn.example.com/avatar.jpg")
    private final String avatarUrl;

    @JsonProperty("height_cm")
    @Schema(description = "키 (cm)", example = "170")
    private final Integer heightCm;

    @JsonProperty("weight_kg")
    @Schema(description = "현재 체중 (kg)", example = "65.5")
    private final Float weightKg;

    @JsonProperty("target_weight_kg")
    @Schema(description = "목표 체중 (kg)", example = "60.0")
    private final Float targetWeightKg;

    @JsonProperty("target_kcal")
    @Schema(description = "일일 목표 칼로리 (kcal)", example = "2000")
    private final Integer targetKcal;

    @JsonProperty("macro_carb_pct")
    @Schema(description = "탄수화물 비율 (%)", example = "50")
    private final Integer macroCarbPct;

    @JsonProperty("macro_protein_pct")
    @Schema(description = "단백질 비율 (%)", example = "30")
    private final Integer macroProteinPct;

    @JsonProperty("macro_fat_pct")
    @Schema(description = "지방 비율 (%)", example = "20")
    private final Integer macroFatPct;

    @JsonProperty("is_onboarded")
    @Schema(description = "온보딩 완료 여부", example = "true")
    private final Boolean isOnboarded;

    public ProfileResponse(User user) {
        this.id = user.getId();
        this.nickname = user.getNickname();
        this.avatarUrl = user.getAvatarUrl();
        this.heightCm = user.getHeightCm();
        this.weightKg = user.getWeightKg();
        this.targetWeightKg = user.getTargetWeightKg();
        this.targetKcal = user.getTargetKcal();
        this.macroCarbPct = user.getMacroCarbPct();
        this.macroProteinPct = user.getMacroProteinPct();
        this.macroFatPct = user.getMacroFatPct();
        this.isOnboarded = user.getIsOnboarded();
    }
}
