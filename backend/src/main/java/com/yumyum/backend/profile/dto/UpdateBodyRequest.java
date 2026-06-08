package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateBodyRequest {

    @JsonProperty("height_cm")
    @Positive
    private Integer heightCm;

    @JsonProperty("weight_kg")
    @Positive
    private Float weightKg;

    @JsonProperty("target_weight_kg")
    @Positive
    private Float targetWeightKg;
}
