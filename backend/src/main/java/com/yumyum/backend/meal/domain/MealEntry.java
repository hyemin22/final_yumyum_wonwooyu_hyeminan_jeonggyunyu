package com.yumyum.backend.meal.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class MealEntry {
    private Long id;
    private Long userId;
    private LocalDateTime eatenAt;
    private String slot;
    private String slotLabel;
    private String photoUrl;
    private String status;
    private Integer kcal;
    private Float carbG;
    private Float proteinG;
    private Float fatG;
    private LocalDateTime createdAt;
}
