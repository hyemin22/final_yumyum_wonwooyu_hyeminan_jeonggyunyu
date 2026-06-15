package com.yumyum.backend.statistics.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MonthlySummary {

    private Long id;
    private Long userId;
    private int year;
    private int month;
    private int kcalTotal;
    private float carbG;
    private float proteinG;
    private float fatG;
    private Integer balanceScore;
}
