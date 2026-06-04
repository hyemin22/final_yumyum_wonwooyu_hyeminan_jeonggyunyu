package com.yumyum.backend.auth.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class User {
    private Long id;
    private String nickname;
    private String avatarUrl;
    private Integer heightCm;
    private Float weightKg;
    private Float targetWeightKg;
    private Integer targetKcal;
    private Integer macroCarbPct;
    private Integer macroProteinPct;
    private Integer macroFatPct;
    private Boolean isOnboarded;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
