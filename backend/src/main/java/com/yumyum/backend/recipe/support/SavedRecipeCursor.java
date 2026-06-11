package com.yumyum.backend.recipe.support;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class SavedRecipeCursor {

    private String sort;
    private Long recipeId;
    private LocalDateTime savedAt;
    private Integer saveCount;
    private Integer cookMinutes;
}
