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
public class GoalPreviewRequest {

    @NotNull
    @Positive
    @JsonProperty("height_cm")
    private Integer heightCm;

    @NotNull
    @Positive
    @JsonProperty("weight_kg")
    private Float weightKg;

    @NotNull
    @Positive
    @JsonProperty("target_weight_kg")
    private Float targetWeightKg;
}
