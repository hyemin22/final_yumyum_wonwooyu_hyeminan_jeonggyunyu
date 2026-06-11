package com.yumyum.backend.recipe.query;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class RecipeListItem {

    private Long id;
    private String title;
    private String thumbnailUrl;
    private String source;
    private Integer durationSec;
    private Integer cookMinutes;
    private String difficulty;
    private Integer kcal;
    private Integer saveCount;
    private LocalDateTime createdAt;
}
