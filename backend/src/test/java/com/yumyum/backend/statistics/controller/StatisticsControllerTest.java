package com.yumyum.backend.statistics.controller;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.statistics.dto.DailySummaryResponse;
import com.yumyum.backend.statistics.dto.MonthlySummaryResponse;
import com.yumyum.backend.statistics.dto.MonthlyTrendResponse;
import com.yumyum.backend.statistics.dto.NutritionResponse;
import com.yumyum.backend.statistics.dto.WeeklySummaryResponse;
import com.yumyum.backend.statistics.service.StatisticsQueryService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StatisticsController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class StatisticsControllerTest {

    private static final long USER_ID = 1L;
    private static final String BEARER = "Bearer valid-token";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StatisticsQueryService statisticsQueryService;

    @MockitoBean
    private JwtProvider jwtProvider;

    // 각 테스트에서 사용할 인증된 사용자 JWT 정보를 구성한다.
    @BeforeEach
    void stubJwt() {
        Claims claims = mock(Claims.class);
        when(jwtProvider.getClaims("valid-token"))
                .thenReturn(claims);
        when(claims.get("type", String.class))
                .thenReturn("access");
        when(claims.getSubject())
                .thenReturn(String.valueOf(USER_ID));
    }

    // 일간 조회 파라미터와 인증 사용자 ID를 서비스에 전달한다.
    @Test
    @DisplayName("일간 통계 조회 성공 → 영양 응답 직렬화")
    void getDailySummary_returnsNutritionResponse() throws Exception {
        LocalDate date = LocalDate.of(2026, 6, 10);
        when(statisticsQueryService.getDailySummary(USER_ID, date))
                .thenReturn(new DailySummaryResponse(
                        date, nutrition(2000), 90));

        mockMvc.perform(get("/summaries/daily")
                        .header("Authorization", BEARER)
                        .queryParam("date", "2026-06-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date")
                        .value("2026-06-10"))
                .andExpect(jsonPath("$.nutrition.kcal_total")
                        .value(2000))
                .andExpect(jsonPath("$.nutrition.carb.grams")
                        .value(250))
                .andExpect(jsonPath("$.nutrition.carb.actual_pct")
                        .value(50))
                .andExpect(jsonPath("$.nutrition.carb.target_pct")
                        .value(50))
                .andExpect(jsonPath("$.nutrition.carb.kcal")
                        .doesNotExist())
                .andExpect(jsonPath("$.balance_score")
                        .value(90));

        verify(statisticsQueryService)
                .getDailySummary(USER_ID, date);
    }

    // 주간 시작일 파라미터를 LocalDate로 변환해 서비스에 전달한다.
    @Test
    @DisplayName("주간 통계 조회 성공 → week_start 전달")
    void getWeeklySummary_passesWeekStart() throws Exception {
        LocalDate weekStart = LocalDate.of(2026, 6, 8);
        when(statisticsQueryService.getWeeklySummary(
                USER_ID, weekStart))
                .thenReturn(new WeeklySummaryResponse(
                        weekStart,
                        LocalDate.of(2026, 6, 14),
                        nutrition(2000),
                        90,
                        List.of()));

        mockMvc.perform(get("/summaries/weekly")
                        .header("Authorization", BEARER)
                        .queryParam("week_start", "2026-06-08"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.week_start")
                        .value("2026-06-08"))
                .andExpect(jsonPath("$.week_end")
                        .value("2026-06-14"))
                .andExpect(jsonPath("$.balance_score")
                        .value(90));

        verify(statisticsQueryService)
                .getWeeklySummary(USER_ID, weekStart);
    }

    // 월간 연월 파라미터와 snake_case 응답 필드를 확인한다.
    @Test
    @DisplayName("월간 통계 조회 성공 → 월간 응답 직렬화")
    void getMonthlySummary_returnsMonthlyResponse()
            throws Exception {
        when(statisticsQueryService.getMonthlySummary(
                USER_ID, 2026, 6))
                .thenReturn(new MonthlySummaryResponse(
                        2026,
                        6,
                        2,
                        nutrition(2700),
                        nutrition(1350),
                        85,
                        List.of(),
                        List.of(new MonthlyTrendResponse(
                                2026, 6, 75, 85))));

        mockMvc.perform(get("/summaries/monthly")
                        .header("Authorization", BEARER)
                        .queryParam("year", "2026")
                        .queryParam("month", "6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recorded_days")
                        .value(2))
                .andExpect(jsonPath("$.average.kcal_total")
                        .value(1350))
                .andExpect(jsonPath("$.six_month_trend[0].kcal_achievement_rate")
                        .value(75))
                .andExpect(jsonPath("$.six_month_trend[0].balance_score")
                        .value(85));

        verify(statisticsQueryService)
                .getMonthlySummary(USER_ID, 2026, 6);
    }

    // 필수 날짜 파라미터가 없으면 공통 잘못된 요청 응답을 반환한다.
    @Test
    @DisplayName("일간 날짜 파라미터 없음 → 400")
    void getDailySummary_missingDate_returnsBadRequest()
            throws Exception {
        mockMvc.perform(get("/summaries/daily")
                        .header("Authorization", BEARER))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));
    }

    // 인증 없이 통계를 조회하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("통계 조회 인증 없음 → 401")
    void getDailySummary_unauthenticated_returnsUnauthorized()
            throws Exception {
        mockMvc.perform(get("/summaries/daily")
                        .queryParam("date", "2026-06-10"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(statisticsQueryService);
    }

    // 컨트롤러 응답 검증에 사용할 사용자 목표와 영양 합계를 구성한다.
    private NutritionResponse nutrition(int kcalTotal) {
        User user = new User();
        user.setMacroCarbPct(50);
        user.setMacroProteinPct(25);
        user.setMacroFatPct(25);
        return new NutritionResponse(
                kcalTotal, 250, 125, 55.5f, user);
    }
}
