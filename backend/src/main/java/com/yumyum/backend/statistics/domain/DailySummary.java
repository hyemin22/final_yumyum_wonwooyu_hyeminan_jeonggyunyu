package com.yumyum.backend.statistics.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class DailySummary {

    private Long id;
    private Long userId;
    private LocalDate day;
    private int kcalTotal;
    private float carbG;
    private float proteinG;
    private float fatG;
    private Integer balanceScore;
}
