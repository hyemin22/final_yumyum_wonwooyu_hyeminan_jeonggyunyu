package com.yumyum.backend.recipe.query;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TagCount {

    private Long id;
    private String name;
    private Long recipeCount;
}
