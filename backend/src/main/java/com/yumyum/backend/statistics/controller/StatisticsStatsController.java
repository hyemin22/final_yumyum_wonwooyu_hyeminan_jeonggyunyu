package com.yumyum.backend.statistics.controller;

import com.yumyum.backend.statistics.dto.MealTimesResponse;
import com.yumyum.backend.statistics.dto.TopFoodsResponse;
import com.yumyum.backend.statistics.service.StatisticsQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "통계")
@RestController
@RequestMapping("/stats")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class StatisticsStatsController {

    private final StatisticsQueryService statisticsQueryService;

    // 로그인 사용자의 지정 월 음식 섭취 순위를 조회한다.
    @Operation(summary = "자주 먹은 음식 순위 조회")
    @GetMapping("/top-foods")
    public ResponseEntity<TopFoodsResponse> getTopFoods(
            @AuthenticationPrincipal Long userId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(
                statisticsQueryService.getTopFoods(
                        userId, year, month));
    }

    // 로그인 사용자의 지정 월 식사 유형별 평균 시각을 조회한다.
    @Operation(summary = "식사 시간 통계 조회")
    @GetMapping("/meal-times")
    public ResponseEntity<MealTimesResponse> getMealTimes(
            @AuthenticationPrincipal Long userId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(
                statisticsQueryService.getMealTimes(
                        userId, year, month));
    }
}
