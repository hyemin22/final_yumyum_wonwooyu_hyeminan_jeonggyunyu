package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.service.SavedRecipeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me/saved")
@RequiredArgsConstructor
public class SavedRecipeListController {

    private final SavedRecipeService savedRecipeService;

    // 로그인 사용자가 저장한 공개 레시피 목록을 정렬·커서 조건으로 조회한다.
    @GetMapping
    public ResponseEntity<RecipeListResponse> getSavedRecipes(
            @AuthenticationPrincipal Long userId,
            @RequestParam(defaultValue = "recent") String sort,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "24") Integer limit) {
        return ResponseEntity.ok(
                savedRecipeService.getSavedRecipes(
                        userId, sort, cursor, limit));
    }
}
