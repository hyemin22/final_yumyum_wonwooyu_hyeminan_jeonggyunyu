package com.yumyum.backend.meal.support;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// 내 사진 목록 커서 — eaten_at DESC 정렬이라 동일 시각 동점을 id로 끊기 위해 (eatenAt, id) 복합으로 담는다.
@Getter
@Setter
@NoArgsConstructor
public class MealPhotoCursor {

    private LocalDateTime eatenAt;
    private Long id;
}
