package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.auth.domain.User;
import lombok.Getter;

@Getter
public class ProfileResponse {

    private final Long id;
    private final String nickname;

    @JsonProperty("avatar_url")
    private final String avatarUrl;

    @JsonProperty("height_cm")
    private final Integer heightCm;

    @JsonProperty("weight_kg")
    private final Float weightKg;

    @JsonProperty("target_weight_kg")
    private final Float targetWeightKg;

    @JsonProperty("target_kcal")
    private final Integer targetKcal;

    @JsonProperty("macro_carb_pct")
    private final Integer macroCarbPct;

    @JsonProperty("macro_protein_pct")
    private final Integer macroProteinPct;

    @JsonProperty("macro_fat_pct")
    private final Integer macroFatPct;

    @JsonProperty("is_onboarded")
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
