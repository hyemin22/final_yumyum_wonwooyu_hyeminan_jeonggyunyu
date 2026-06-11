package com.yumyum.backend.recipe.query;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RecipeChapter {

    private Long id;
    private Integer orderIdx;
    private Integer startSec;
    private Integer endSec;
    private String title;
    private String thumbnailUrl;
}
