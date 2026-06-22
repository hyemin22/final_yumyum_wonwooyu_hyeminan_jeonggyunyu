package com.yumyum.backend.recommendation.controller;

import com.yumyum.backend.recommendation.dto.NutritionInsightResponse;
import com.yumyum.backend.recommendation.service.NutritionInsightService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/insights")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class NutritionInsightController {

    private final NutritionInsightService nutritionInsightService;

    // 홈·마이페이지용 일·주·월 영양 인사이트를 한 번에 조회한다(당일 1회 생성·캐싱).
    @GetMapping
    public ResponseEntity<NutritionInsightResponse> getInsight(
            @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(nutritionInsightService.getInsight(userId));
    }
}
