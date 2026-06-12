package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.recipe.dto.RecipeSaveResponse;
import com.yumyum.backend.recipe.service.SavedRecipeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/recipes")
@RequiredArgsConstructor
public class SavedRecipeController {

    private final SavedRecipeService savedRecipeService;

    // 로그인 사용자가 공개 레시피를 저장한다.
    @PostMapping("/{recipeId}/save")
    public ResponseEntity<RecipeSaveResponse> saveRecipe(
            @PathVariable Long recipeId,
            @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(
                savedRecipeService.saveRecipe(userId, recipeId));
    }

    // 로그인 사용자가 저장한 공개 레시피를 저장 목록에서 취소한다.
    @DeleteMapping("/{recipeId}/save")
    public ResponseEntity<RecipeSaveResponse> cancelRecipeSave(
            @PathVariable Long recipeId,
            @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(
                savedRecipeService.cancelRecipeSave(userId, recipeId));
    }
}
