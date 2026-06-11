package com.yumyum.backend.recipe.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.RecipeSaveResponse;
import com.yumyum.backend.recipe.mapper.SavedRecipeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SavedRecipeService {

    private final SavedRecipeMapper savedRecipeMapper;

    // 공개 레시피를 저장하고 실제로 저장 관계가 생성된 경우에만 저장 수를 증가시킨다.
    @Transactional
    public RecipeSaveResponse saveRecipe(
            Long userId,
            Long recipeId) {
        int saveCount = findLiveRecipeSaveCount(recipeId);
        int insertedRows =
                savedRecipeMapper.insertSavedRecipe(userId, recipeId);

        if (insertedRows == 1) {
            savedRecipeMapper.incrementRecipeSaveCount(recipeId);
            saveCount++;
        }

        return new RecipeSaveResponse(true, saveCount);
    }

    // 공개 레시피의 저장 관계를 삭제하고 실제로 삭제된 경우에만 저장 수를 감소시킨다.
    @Transactional
    public RecipeSaveResponse cancelRecipeSave(
            Long userId,
            Long recipeId) {
        int saveCount = findLiveRecipeSaveCount(recipeId);
        int deletedRows =
                savedRecipeMapper.deleteSavedRecipe(userId, recipeId);

        if (deletedRows == 1) {
            savedRecipeMapper.decrementRecipeSaveCount(recipeId);
            saveCount = Math.max(saveCount - 1, 0);
        }

        return new RecipeSaveResponse(false, saveCount);
    }

    // 공개 상태인 레시피를 잠금 조회하고 존재하지 않으면 레시피 없음 예외를 발생시킨다.
    private int findLiveRecipeSaveCount(Long recipeId) {
        Integer saveCount =
                savedRecipeMapper.findLiveRecipeSaveCountForUpdate(recipeId);

        if (saveCount == null) {
            throw new BusinessException(ErrorCode.RECIPE_NOT_FOUND);
        }
        return saveCount;
    }
}
