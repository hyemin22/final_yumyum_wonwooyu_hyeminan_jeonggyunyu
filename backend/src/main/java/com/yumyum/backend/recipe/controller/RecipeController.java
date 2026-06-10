package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.service.RecipeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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
}
