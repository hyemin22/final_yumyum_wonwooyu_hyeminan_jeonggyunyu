package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.recipe.dto.MyRecipeListResponse;
import com.yumyum.backend.recipe.service.MyRecipeListService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me/recipes")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MyRecipeListController {

    private final MyRecipeListService myRecipeListService;

    // 로그인 사용자가 import한 영상(레시피) 목록을 최신순·커서로 조회한다(processing/review/live/failed 모두 포함).
    @GetMapping
    public ResponseEntity<MyRecipeListResponse> getMyRecipes(
            @AuthenticationPrincipal Long userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(
                myRecipeListService.getMyRecipes(userId, cursor, limit));
    }
}
