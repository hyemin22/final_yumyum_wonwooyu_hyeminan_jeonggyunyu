package com.yumyum.backend.statistics.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class WeeklySummary {

    private Long id;
    private Long userId;
    private LocalDate weekStart;
    private int kcalTotal;
    private float carbG;
    private float proteinG;
    private float fatG;
    private Integer balanceScore;
}
