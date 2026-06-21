package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.recipe.dto.RecipeImportRequest;
import com.yumyum.backend.recipe.dto.RecipeImportResponse;
import com.yumyum.backend.recipe.dto.RecipeImportStatusResponse;
import com.yumyum.backend.recipe.service.RecipeImportService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/my-recipes")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MyRecipeController {

    private final RecipeImportService recipeImportService;

    /**
     * 유튜브 영상 링크를 받아 레시피 import를 시작한다.
     * 즉시 {recipe_id, status:"processing"}을 반환하고 백그라운드에서 처리된다.
     * 클라이언트는 /my-recipes/{recipeId}/status를 1.5~2초 간격으로 폴링한다.
     */
    @PostMapping("/import")
    public ResponseEntity<RecipeImportResponse> importRecipe(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody RecipeImportRequest request) {
        return ResponseEntity.ok(recipeImportService.importRecipe(userId, request));
    }

    /**
     * import 진행 상태를 조회한다.
     * status: processing / review / live / failed
     * stage: transcript / ai (처리 중에만 존재하는 휘발성 값)
     */
    @GetMapping("/{recipeId}/status")
    public ResponseEntity<RecipeImportStatusResponse> getImportStatus(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long recipeId) {
        return ResponseEntity.ok(recipeImportService.getImportStatus(userId, recipeId));
    }
}
