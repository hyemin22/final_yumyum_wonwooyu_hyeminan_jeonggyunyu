package com.yumyum.backend.meal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateMealRequest {

    private String slot;

    @JsonProperty("slot_label")
    private String slotLabel;

    @PositiveOrZero
    private Integer kcal;

    @JsonProperty("carb_g")
    @PositiveOrZero
    private Float carbG;

    @JsonProperty("protein_g")
    @PositiveOrZero
    private Float proteinG;

    @JsonProperty("fat_g")
    @PositiveOrZero
    private Float fatG;
}
