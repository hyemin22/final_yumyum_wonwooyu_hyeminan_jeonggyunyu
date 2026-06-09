package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "추천 목표 미리보기 요청")
public class GoalPreviewRequest {

    @NotNull
    @Positive
    @JsonProperty("height_cm")
    @Schema(description = "키 (cm)", example = "170")
    private Integer heightCm;

    @NotNull
    @Positive
    @JsonProperty("weight_kg")
    @Schema(description = "현재 체중 (kg)", example = "65.5")
    private Float weightKg;

    @NotNull
    @Positive
    @JsonProperty("target_weight_kg")
    @Schema(description = "목표 체중 (kg)", example = "60.0")
    private Float targetWeightKg;
}
