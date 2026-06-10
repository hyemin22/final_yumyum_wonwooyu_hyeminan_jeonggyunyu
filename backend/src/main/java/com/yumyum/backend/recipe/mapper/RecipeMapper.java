package com.yumyum.backend.recipe.mapper;

import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recipe.query.RecipeListQuery;
import com.yumyum.backend.recipe.query.RecipeSearchQuery;
import com.yumyum.backend.recipe.query.RecipeSuggestion;
import com.yumyum.backend.recipe.query.RecipeTagRow;
import com.yumyum.backend.recipe.query.TagCount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RecipeMapper {

    // 공개 상태인 레시피를 필터·정렬·커서 조건에 따라 조회한다
    List<RecipeListItem> findPublicRecipes(RecipeListQuery query);

    // 목록에 포함된 레시피의 태그를 한 번에 조회한다
    List<RecipeTagRow> findTagsByRecipeIds(@Param("recipeIds") List<Long> recipeIds);

    // 제목과 필터 조건에 맞는 공개 레시피를 조회한다
    List<RecipeListItem> searchPublicRecipes(RecipeSearchQuery query);

    // 커서와 페이지 크기를 제외한 전체 검색 결과 수를 조회한다
    long countPublicRecipes(RecipeSearchQuery query);

    // 전체 검색 결과에서 선택하지 않은 관련 태그를 조회한다
    List<TagCount> findRelatedTags(RecipeSearchQuery query);

    // 입력 문구를 포함하는 실제 공개 레시피 제목을 조회한다
    List<RecipeSuggestion> findTitleSuggestions(
            @Param("keyword") String keyword,
            @Param("limit") int limit);
}
