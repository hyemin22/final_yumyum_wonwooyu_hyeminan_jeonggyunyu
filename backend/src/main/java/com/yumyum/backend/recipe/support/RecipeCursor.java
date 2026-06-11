package com.yumyum.backend.recipe.support;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class RecipeCursor {

    private String sort;
    private Long id;
    private LocalDateTime createdAt;
    private Integer saveCount;
    private Integer cookMinutes;
}
