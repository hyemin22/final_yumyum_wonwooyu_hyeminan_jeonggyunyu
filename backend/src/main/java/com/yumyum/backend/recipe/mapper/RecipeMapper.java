package com.yumyum.backend.recipe.mapper;

import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recipe.query.RecipeListQuery;
import com.yumyum.backend.recipe.query.RecipeTagRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RecipeMapper {

    // 공개 상태인 레시피를 필터·정렬·커서 조건에 따라 조회한다
    List<RecipeListItem> findPublicRecipes(RecipeListQuery query);

    // 목록에 포함된 레시피의 태그를 한 번에 조회한다
    List<RecipeTagRow> findTagsByRecipeIds(@Param("recipeIds") List<Long> recipeIds);
}
