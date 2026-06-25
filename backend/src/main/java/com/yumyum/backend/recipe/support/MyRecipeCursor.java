package com.yumyum.backend.recipe.support;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 내 영상 목록 커서 — 최신순(id DESC) 단일 기준이라 마지막 레시피 id만 담는다.
@Getter
@Setter
@NoArgsConstructor
public class MyRecipeCursor {

    private String sort;
    private Long recipeId;
    private java.time.LocalDateTime createdAt;
    private Integer saveCount;
    private Integer cookMinutes;
}
