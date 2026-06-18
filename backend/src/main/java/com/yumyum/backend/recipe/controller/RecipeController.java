package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.recipe.dto.RecipeChapterListResponse;
import com.yumyum.backend.recipe.dto.RecipeDetailResponse;
import com.yumyum.backend.recipe.dto.RecipeIngredientReplaceRequest;
import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.dto.RecipeMetaUpdateRequest;
import com.yumyum.backend.recipe.dto.RecipeNutritionUpdateRequest;
import com.yumyum.backend.recipe.dto.RecipeSearchResponse;
import com.yumyum.backend.recipe.dto.RecipeStepReplaceRequest;
import com.yumyum.backend.recipe.dto.RecipeSuggestionListResponse;
import com.yumyum.backend.recipe.service.RecipeService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/recipes")
@RequiredArgsConstructor
public class RecipeController {

    private final RecipeService recipeService;

    // 공개된 레시피 목록을 필터·정렬 조건과 커서 페이지네이션으로 조회한다
    @GetMapping
    public ResponseEntity<RecipeListResponse> getRecipes(
            @RequestParam(required = false) List<String> tags,
            @RequestParam(required = false) List<String> difficulties,
            @RequestParam(name = "max_minutes", required = false) Integer maxMinutes,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "24") Integer limit) {
        return ResponseEntity.ok(recipeService.getRecipes(
                tags, difficulties, maxMinutes, sort, cursor, limit));
    }

    // 제목과 필터 조건에 맞는 공개 레시피를 검색한다
    @GetMapping("/search")
    public ResponseEntity<RecipeSearchResponse> searchRecipes(
            @RequestParam String q,
            @RequestParam(required = false) List<String> tags,
            @RequestParam(required = false) List<String> difficulties,
            @RequestParam(name = "max_minutes", required = false) Integer maxMinutes,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "24") Integer limit) {
        return ResponseEntity.ok(recipeService.searchRecipes(
                q, tags, difficulties, maxMinutes, sort, cursor, limit));
    }

    // 입력 문구를 포함하는 공개 레시피 제목 자동완성 목록을 조회한다
    @GetMapping("/search/suggestions")
    public ResponseEntity<RecipeSuggestionListResponse> getSuggestions(
            @RequestParam String q,
            @RequestParam(defaultValue = "5") Integer limit) {
        return ResponseEntity.ok(recipeService.getSuggestions(q, limit));
    }

    // 레시피의 기본 정보와 영양성분, 재료, 조리 단계 및 사용자별 상태를 조회한다.
    // 토큰 없이도 live 레시피는 조회 가능하지만, OWNER 확인(review/processing 비공개 레시피·is_owner 응답)을 위해 토큰 전달 권장.
    @GetMapping("/{recipeId}")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<RecipeDetailResponse> getRecipeDetail(
            @PathVariable Long recipeId,
            @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(
                recipeService.getRecipeDetail(recipeId, userId));
    }

    // 레시피 영상의 재생 구간별 챕터 목록을 조회한다.
    // 토큰 없이도 live 레시피는 조회 가능하지만, OWNER 확인을 위해 토큰 전달 권장.
    @GetMapping("/{recipeId}/chapters")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<RecipeChapterListResponse> getRecipeChapters(
            @PathVariable Long recipeId,
            @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(
                recipeService.getRecipeChapters(recipeId, userId));
    }

    // OWNER가 레시피 제목과 태그를 수정한다.
    @PatchMapping("/{recipeId}")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> updateRecipeMeta(
            @PathVariable Long recipeId,
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody RecipeMetaUpdateRequest request) {
        recipeService.updateRecipeMeta(recipeId, userId, request);
        return ResponseEntity.noContent().build();
    }

    // OWNER가 레시피 전체 분량의 예상 영양성분을 수정한다.
    @PatchMapping("/{recipeId}/nutrition")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> updateRecipeNutrition(
            @PathVariable Long recipeId,
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody RecipeNutritionUpdateRequest request) {
        recipeService.updateRecipeNutrition(
                recipeId, userId, request);
        return ResponseEntity.noContent().build();
    }

    // OWNER가 레시피 재료를 요청 배열의 순서대로 전체 교체한다.
    @PutMapping("/{recipeId}/ingredients")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> replaceRecipeIngredients(
            @PathVariable Long recipeId,
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody RecipeIngredientReplaceRequest request) {
        recipeService.replaceRecipeIngredients(
                recipeId, userId, request);
        return ResponseEntity.noContent().build();
    }

    // OWNER가 레시피 조리 단계를 요청 배열의 순서대로 전체 교체한다.
    @PutMapping("/{recipeId}/steps")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> replaceRecipeSteps(
            @PathVariable Long recipeId,
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody RecipeStepReplaceRequest request) {
        recipeService.replaceRecipeSteps(
                recipeId, userId, request);
        return ResponseEntity.noContent().build();
    }

    // OWNER가 레시피와 모든 연관 데이터를 삭제한다.
    @DeleteMapping("/{recipeId}")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> deleteRecipe(
            @PathVariable Long recipeId,
            @AuthenticationPrincipal Long userId) {
        recipeService.deleteRecipe(recipeId, userId);
        return ResponseEntity.noContent().build();
    }

    // review 상태인 내 레시피를 공개(live)한다.
    @PostMapping("/{recipeId}/publish")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> publishRecipe(
            @PathVariable Long recipeId,
            @AuthenticationPrincipal Long userId) {
        recipeService.publishRecipe(recipeId, userId);
        return ResponseEntity.noContent().build();
    }
}
