package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.recipe.dto.MyRecipeListResponse;
import com.yumyum.backend.recipe.service.MyRecipeListService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "마이페이지")
@RestController
@RequestMapping("/me/recipes")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MyRecipeListController {

    private final MyRecipeListService myRecipeListService;

    @Operation(
            summary = "내 영상 목록 조회",
            description = "내가 가져온(import) 영상(레시피)을 최신순(id DESC)으로 커서 페이지네이션 조회한다. "
                    + "processing·review·live·failed 모든 status를 포함한다(본인만 조회). "
                    + "cursor를 생략하면 첫 페이지를 반환하고, 응답의 next_cursor를 다음 요청의 cursor로 전달하면 이어서 조회한다. "
                    + "limit 기본 20, 최대 100.")
    @GetMapping
    public ResponseEntity<MyRecipeListResponse> getMyRecipes(
            @AuthenticationPrincipal Long userId,
            @Parameter(description = "이전 응답의 next_cursor 값") @RequestParam(required = false) String cursor,
            @Parameter(description = "페이지 크기(1~100, 기본 20)") @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(
                myRecipeListService.getMyRecipes(userId, cursor, limit));
    }
}
