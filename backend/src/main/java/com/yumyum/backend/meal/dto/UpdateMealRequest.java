package com.yumyum.backend.meal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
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
}
