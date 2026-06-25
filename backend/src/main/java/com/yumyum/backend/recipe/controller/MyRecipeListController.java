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
            description = "내가 게시 완료(live)한 영상(레시피)을 정렬 및 커서 조건으로 조회한다. "
                    + "마이페이지 탭은 도메인 공통으로 완료 상태만 노출하며, 처리중·실패한 import는 포함하지 않는다. "
                    + "cursor를 생략하면 첫 페이지를 반환하고, 응답의 next_cursor를 다음 요청의 cursor로 전달하면 이어서 조회한다. "
                    + "limit 기본 20, 최대 100.")
    @GetMapping
    public ResponseEntity<MyRecipeListResponse> getMyRecipes(
            @AuthenticationPrincipal Long userId,
            @Parameter(description = "정렬 방식 (recent, popular, shortest)") @RequestParam(defaultValue = "recent") String sort,
            @Parameter(description = "이전 응답의 next_cursor 값") @RequestParam(required = false) String cursor,
            @Parameter(description = "페이지 크기(1~100, 기본 20)") @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(
                myRecipeListService.getMyRecipes(userId, sort, cursor, limit));
    }
}
