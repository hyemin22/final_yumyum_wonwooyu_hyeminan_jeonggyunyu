package com.yumyum.backend.recipe.mapper;

import com.yumyum.backend.recipe.query.SavedRecipeListItem;
import com.yumyum.backend.recipe.query.SavedRecipeListQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SavedRecipeMapper {

    // 공개 레시피의 저장 수를 변경 트랜잭션 동안 잠금 조회한다.
    Integer findLiveRecipeSaveCountForUpdate(Long recipeId);

    // 사용자와 레시피의 저장 관계를 생성하고 중복 관계는 생성하지 않는다.
    int insertSavedRecipe(
            @Param("userId") Long userId,
            @Param("recipeId") Long recipeId);

    // 사용자와 레시피의 저장 관계를 삭제한다.
    int deleteSavedRecipe(
            @Param("userId") Long userId,
            @Param("recipeId") Long recipeId);

    // 레시피 저장 수를 원자적으로 1 증가시킨다.
    int incrementRecipeSaveCount(Long recipeId);

    // 레시피 저장 수를 0 미만으로 내리지 않고 원자적으로 1 감소시킨다.
    int decrementRecipeSaveCount(Long recipeId);

    // 사용자가 저장한 공개 레시피를 정렬·커서 조건에 따라 조회한다.
    List<SavedRecipeListItem> findSavedRecipes(
            SavedRecipeListQuery query);

    // 사용자가 저장한 공개(live) 레시피의 총 개수를 조회한다.
    long countByUser(@Param("userId") Long userId);
}
