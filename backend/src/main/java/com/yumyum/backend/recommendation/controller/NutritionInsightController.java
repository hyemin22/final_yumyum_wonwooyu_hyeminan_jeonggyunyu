package com.yumyum.backend.recommendation.controller;

import com.yumyum.backend.recommendation.dto.NutritionInsightResponse;
import com.yumyum.backend.recommendation.service.NutritionInsightService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "인사이트")
@RestController
@RequestMapping("/insights")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class NutritionInsightController {

    private final NutritionInsightService nutritionInsightService;

    @Operation(
            summary = "일·주·월 영양 인사이트 조회",
            description = "홈·마이페이지용 오늘·이번 주·이번 달 영양 인사이트를 한 번에 반환한다(daily/weekly/monthly). "
                    + "GMS 1회 호출로 생성해 사용자당 하루 1회 캐싱하며(요청 시점 lazy 생성, 스케줄러 아님), 같은 날 재호출은 캐시를 반환한다. "
                    + "전 기간 기록이 없으면 GMS 호출 없이 안내 문구를 반환한다. GMS 호출 실패 시 502.")
    @GetMapping
    public ResponseEntity<NutritionInsightResponse> getInsight(
            @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(nutritionInsightService.getInsight(userId));
    }
}
