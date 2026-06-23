package com.yumyum.backend.recommendation.controller;

import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recommendation.dto.RecommendationKeywordsResponse;
import com.yumyum.backend.recommendation.service.RecommendationKeywordService;
import com.yumyum.backend.recommendation.service.RecommendationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/recommendations")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final RecommendationKeywordService recommendationKeywordService;

    // 오늘 부족한 매크로 기반 키워드로 공개 레시피를 추천한다. 매칭 결과가 없으면 인기순으로 폴백한다.
    @GetMapping
    public ResponseEntity<RecipeListResponse> getRecommendations(
            @AuthenticationPrincipal Long userId,
            @RequestParam(name = "max_minutes", required = false) Integer maxMinutes,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) List<String> exclude,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(recommendationService.getRecommendations(
                userId, maxMinutes, difficulty, exclude, sort, cursor, limit));
    }

    // 오늘 추천 키워드와 지난 7일 인사이트를 조회한다. 하루 1회만 GMS로 새로 생성하고 그 외에는 캐시를 반환한다.
    @GetMapping("/keywords")
    public ResponseEntity<RecommendationKeywordsResponse> getKeywords(
            @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(recommendationKeywordService.getKeywords(userId));
    }
}
