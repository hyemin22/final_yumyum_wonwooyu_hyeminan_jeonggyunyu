package com.yumyum.backend.statistics.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.statistics.dto.MealTimeItemResponse;
import com.yumyum.backend.statistics.dto.MealTimesResponse;
import com.yumyum.backend.statistics.dto.TopFoodItemResponse;
import com.yumyum.backend.statistics.dto.TopFoodsResponse;
import com.yumyum.backend.statistics.query.TopFoodAggregate;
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

import java.time.LocalTime;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StatisticsStatsController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class StatisticsStatsControllerTest {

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

    // 음식 순위의 연월 파라미터와 인증 사용자 ID를 서비스에 전달한다.
    @Test
    @DisplayName("음식 순위 조회 성공 → 순위 응답 직렬화")
    void getTopFoods_returnsRankedItems() throws Exception {
        TopFoodAggregate aggregate = new TopFoodAggregate();
        aggregate.setFoodId(1L);
        aggregate.setName("닭가슴살");
        aggregate.setMealCount(2);
        when(statisticsQueryService.getTopFoods(
                USER_ID, 2026, 6))
                .thenReturn(new TopFoodsResponse(
                        2026,
                        6,
                        List.of(new TopFoodItemResponse(
                                1, aggregate))));

        mockMvc.perform(get("/stats/top-foods")
                        .header("Authorization", BEARER)
                        .queryParam("year", "2026")
                        .queryParam("month", "6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2026))
                .andExpect(jsonPath("$.month").value(6))
                .andExpect(jsonPath("$.items[0].rank")
                        .value(1))
                .andExpect(jsonPath("$.items[0].food_id")
                        .value(1))
                .andExpect(jsonPath("$.items[0].name")
                        .value("닭가슴살"))
                .andExpect(jsonPath("$.items[0].meal_count")
                        .value(2));

        verify(statisticsQueryService)
                .getTopFoods(USER_ID, 2026, 6);
    }

    // 식사 시간의 snake_case 필드와 HH:mm 시각 형식을 반환한다.
    @Test
    @DisplayName("식사 시간 조회 성공 → 평균 시각 직렬화")
    void getMealTimes_returnsFormattedTimes() throws Exception {
        when(statisticsQueryService.getMealTimes(
                USER_ID, 2026, 6))
                .thenReturn(new MealTimesResponse(
                        2026,
                        6,
                        List.of(
                                new MealTimeItemResponse(
                                        "breakfast",
                                        LocalTime.of(8, 30),
                                        2),
                                new MealTimeItemResponse(
                                        "lunch",
                                        null,
                                        0),
                                new MealTimeItemResponse(
                                        "dinner",
                                        LocalTime.MIDNIGHT,
                                        2))));

        mockMvc.perform(get("/stats/meal-times")
                        .header("Authorization", BEARER)
                        .queryParam("year", "2026")
                        .queryParam("month", "6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].slot")
                        .value("breakfast"))
                .andExpect(jsonPath("$.items[0].average_time")
                        .value("08:30"))
                .andExpect(jsonPath("$.items[0].meal_count")
                        .value(2))
                .andExpect(jsonPath("$.items[1].average_time")
                        .doesNotExist())
                .andExpect(jsonPath("$.items[1].meal_count")
                        .value(0))
                .andExpect(jsonPath("$.items[2].average_time")
                        .value("00:00"));

        verify(statisticsQueryService)
                .getMealTimes(USER_ID, 2026, 6);
    }

    // 인증 없이 음식 순위를 조회하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("음식 순위 인증 없음 → 401")
    void getTopFoods_unauthenticated_returnsUnauthorized()
            throws Exception {
        mockMvc.perform(get("/stats/top-foods")
                        .queryParam("year", "2026")
                        .queryParam("month", "6"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(statisticsQueryService);
    }

    // 인증 없이 식사 시간을 조회하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("식사 시간 인증 없음 → 401")
    void getMealTimes_unauthenticated_returnsUnauthorized()
            throws Exception {
        mockMvc.perform(get("/stats/meal-times")
                        .queryParam("year", "2026")
                        .queryParam("month", "6"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(statisticsQueryService);
    }
}
