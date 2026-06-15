package com.yumyum.backend.statistics.controller;

import com.yumyum.backend.statistics.dto.DailySummaryResponse;
import com.yumyum.backend.statistics.dto.MonthlySummaryResponse;
import com.yumyum.backend.statistics.dto.WeeklySummaryResponse;
import com.yumyum.backend.statistics.service.StatisticsQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "통계")
@RestController
@RequestMapping("/summaries")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class StatisticsController {

    private final StatisticsQueryService statisticsQueryService;

    // 로그인 사용자의 지정 날짜 일간 통계를 조회한다.
    @Operation(summary = "일간 통계 조회")
    @GetMapping("/daily")
    public ResponseEntity<DailySummaryResponse> getDailySummary(
            @AuthenticationPrincipal Long userId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {
        return ResponseEntity.ok(
                statisticsQueryService.getDailySummary(userId, date));
    }

    // 로그인 사용자의 월요일 기준 주간 통계를 조회한다.
    @Operation(summary = "주간 통계 조회")
    @GetMapping("/weekly")
    public ResponseEntity<WeeklySummaryResponse> getWeeklySummary(
            @AuthenticationPrincipal Long userId,
            @RequestParam(name = "week_start")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate weekStart) {
        return ResponseEntity.ok(
                statisticsQueryService.getWeeklySummary(
                        userId, weekStart));
    }

    // 로그인 사용자의 지정 연월 통계를 조회한다.
    @Operation(summary = "월간 통계 조회")
    @GetMapping("/monthly")
    public ResponseEntity<MonthlySummaryResponse> getMonthlySummary(
            @AuthenticationPrincipal Long userId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(
                statisticsQueryService.getMonthlySummary(
                        userId, year, month));
    }
}
