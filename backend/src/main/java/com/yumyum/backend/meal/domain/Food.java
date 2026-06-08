package com.yumyum.backend.meal.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class Food {
    private Long id;
    private String foodCode;
    private String name;
    private String maker;
    private String category;
    private Float baseAmountG;
    private Integer kcal;
    private Float carbG;
    private Float proteinG;
    private Float fatG;
    private String source;
}
