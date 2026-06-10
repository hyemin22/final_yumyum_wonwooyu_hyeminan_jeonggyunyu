package com.yumyum.backend.recipe.query;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RecipeSuggestion {

    private String keyword;
    private Long matchCount;
}
