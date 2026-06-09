package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "신체정보 수정 요청 (수정할 필드만 포함)")
public class UpdateBodyRequest {

    @JsonProperty("height_cm")
    @Positive
    @Schema(description = "키 (cm)", example = "170")
    private Integer heightCm;

    @JsonProperty("weight_kg")
    @Positive
    @Schema(description = "현재 체중 (kg)", example = "65.5")
    private Float weightKg;

    @JsonProperty("target_weight_kg")
    @Positive
    @Schema(description = "목표 체중 (kg)", example = "60.0")
    private Float targetWeightKg;
}
