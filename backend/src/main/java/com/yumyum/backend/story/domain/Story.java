package com.yumyum.backend.story.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class Story {
    private Long id;
    private Long userId;
    private String kind;
    private LocalDate storyDate;
    private Integer totalKcal;   // 생성 시점 합계 스냅샷
    private Float carbG;
    private Float proteinG;
    private Float fatG;
    private LocalDateTime createdAt;
}
