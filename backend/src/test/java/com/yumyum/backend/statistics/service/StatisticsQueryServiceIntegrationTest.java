package com.yumyum.backend.statistics.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.statistics.dto.DailySummaryResponse;
import com.yumyum.backend.statistics.dto.MealTimeItemResponse;
import com.yumyum.backend.statistics.dto.MealTimesResponse;
import com.yumyum.backend.statistics.dto.MonthlySummaryResponse;
import com.yumyum.backend.statistics.dto.TopFoodItemResponse;
import com.yumyum.backend.statistics.dto.TopFoodsResponse;
import com.yumyum.backend.statistics.dto.WeeklySummaryResponse;
import com.yumyum.backend.statistics.support.BalanceScoreCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@MybatisTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Import({
        StatisticsQueryService.class,
        SummaryAggregationService.class,
        BalanceScoreCalculator.class
})
@Sql(scripts = {
        "classpath:sql/statistics-schema.sql",
        "classpath:sql/statistics-data.sql"
})
class StatisticsQueryServiceIntegrationTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("statistics_query_service_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private StatisticsQueryService queryService;

    @Autowired
    private SummaryAggregationService aggregationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Testcontainers가 실행한 MySQL 접속 정보를 테스트 데이터소스에 등록한다.
    @DynamicPropertySource
    static void configureDatasource(
            DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add(
                "spring.datasource.username", MYSQL::getUsername);
        registry.add(
                "spring.datasource.password", MYSQL::getPassword);
        registry.add(
                "spring.datasource.driver-class-name",
                MYSQL::getDriverClassName);
    }

    // 기록된 날짜는 식사 합계와 탄단지 실제·목표 비율을 반환한다.
    @Test
    @DisplayName("일간 통계 조회 → 합계와 탄단지 비율 반환")
    void getDailySummary_recordedDay_returnsNutrition() {
        aggregationService.recalculateForDate(
                1L, LocalDate.of(2026, 6, 10));

        DailySummaryResponse result =
                queryService.getDailySummary(
                        1L, LocalDate.of(2026, 6, 10));

        assertThat(result.getNutrition().getKcalTotal())
                .isEqualTo(2000);
        assertThat(result.getNutrition().getCarb().getGrams())
                .isEqualTo(250f);
        assertThat(result.getNutrition().getCarb().getActualPct())
                .isEqualTo(50f);
        assertThat(result.getNutrition().getCarb().getTargetPct())
                .isEqualTo(50);
        assertThat(result.getNutrition().getProtein().getActualPct())
                .isEqualTo(25f);
        assertThat(result.getNutrition().getFat().getActualPct())
                .isEqualTo(25f);
        assertThat(result.getBalanceScore()).isEqualTo(100);
    }

    // 일간 통계가 없는 날짜는 합계를 0으로 채우고 점수는 null로 반환한다.
    @Test
    @DisplayName("일간 통계 없음 → 영양값 0, balance_score null")
    void getDailySummary_emptyDay_returnsZero() {
        DailySummaryResponse result =
                queryService.getDailySummary(
                        1L, LocalDate.of(2026, 6, 9));

        assertThat(result.getNutrition().getKcalTotal()).isZero();
        assertThat(result.getNutrition().getCarb().getGrams())
                .isZero();
        assertThat(result.getNutrition().getCarb().getActualPct())
                .isZero();
        assertThat(result.getBalanceScore()).isNull();
    }

    // 주간 응답은 기록이 없는 날짜도 포함해 월요일부터 일요일까지 반환한다.
    @Test
    @DisplayName("주간 통계 조회 → 빈 날짜를 포함해 7일 반환")
    void getWeeklySummary_returnsSevenDays() {
        aggregationService.recalculateForDate(
                1L, LocalDate.of(2026, 6, 10));

        WeeklySummaryResponse result =
                queryService.getWeeklySummary(
                        1L, LocalDate.of(2026, 6, 8));

        assertThat(result.getWeekEnd())
                .isEqualTo(LocalDate.of(2026, 6, 14));
        assertThat(result.getDays()).hasSize(7);
        assertThat(result.getDays().get(0).getDate())
                .isEqualTo(LocalDate.of(2026, 6, 8));
        assertThat(result.getDays().get(0)
                .getNutrition().getKcalTotal()).isZero();
        assertThat(result.getDays().get(2).getDate())
                .isEqualTo(LocalDate.of(2026, 6, 10));
        assertThat(result.getDays().get(2)
                .getNutrition().getKcalTotal()).isEqualTo(2000);
    }

    // 월요일이 아닌 주간 시작일은 잘못된 요청으로 처리한다.
    @Test
    @DisplayName("주간 시작일이 월요일이 아니면 INVALID_INPUT")
    void getWeeklySummary_nonMonday_throwsInvalidInput() {
        assertThatThrownBy(() -> queryService.getWeeklySummary(
                1L, LocalDate.of(2026, 6, 10)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // 월간 평균은 기록이 존재하는 일수만 분모로 사용한다.
    @Test
    @DisplayName("월간 통계 조회 → 기록일 기준 평균과 전체 달력 반환")
    void getMonthlySummary_usesRecordedDaysForAverage() {
        aggregationService.recalculateForDate(
                1L, LocalDate.of(2026, 6, 10));
        aggregationService.recalculateForDate(
                1L, LocalDate.of(2026, 6, 11));

        MonthlySummaryResponse result =
                queryService.getMonthlySummary(1L, 2026, 6);

        assertThat(result.getRecordedDays()).isEqualTo(2);
        assertThat(result.getTotal().getKcalTotal())
                .isEqualTo(2700);
        assertThat(result.getAverage().getKcalTotal())
                .isEqualTo(1350);
        assertThat(result.getCalendar()).hasSize(30);
        assertThat(result.getCalendar().get(0).getDate())
                .isEqualTo(LocalDate.of(2026, 6, 1));
        assertThat(result.getCalendar().get(9)
                .getNutrition().getKcalTotal()).isEqualTo(2000);
        assertThat(result.getCalendar().get(10)
                .getNutrition().getKcalTotal()).isEqualTo(700);
    }

    // 6개월 추이는 연도 경계를 넘어 요청 월까지 빈 월을 포함해 반환한다.
    @Test
    @DisplayName("6개월 추이 → 연도 경계와 빈 월 포함")
    void getMonthlySummary_trendCrossesYearAndFillsEmptyMonths() {
        insertDailySummary(
                LocalDate.of(2025, 12, 10), 1000, 80);
        insertMonthlySummary(2025, 12, 1000, 80);
        insertDailySummary(
                LocalDate.of(2026, 1, 10), 1200, 90);
        insertMonthlySummary(2026, 1, 1200, 90);

        MonthlySummaryResponse result =
                queryService.getMonthlySummary(1L, 2026, 1);

        assertThat(result.getSixMonthTrend()).hasSize(6);
        assertThat(result.getSixMonthTrend())
                .extracting(
                        trend -> trend.getYear(),
                        trend -> trend.getMonth())
                .containsExactly(
                        tuple(2025, 8),
                        tuple(2025, 9),
                        tuple(2025, 10),
                        tuple(2025, 11),
                        tuple(2025, 12),
                        tuple(2026, 1));
        assertThat(result.getSixMonthTrend().get(0)
                .getAverageKcal()).isZero();
        assertThat(result.getSixMonthTrend().get(0)
                .getBalanceScore()).isNull();
        assertThat(result.getSixMonthTrend().get(4)
                .getAverageKcal()).isEqualTo(1000);
        assertThat(result.getSixMonthTrend().get(5)
                .getAverageKcal()).isEqualTo(1200);
    }

    // 목표 미설정 사용자는 실제 섭취값을 반환하되 목표 비율은 null로 유지한다.
    @Test
    @DisplayName("목표 미설정 사용자 → target_pct null")
    void getDailySummary_withoutGoal_returnsNullTargets() {
        aggregationService.recalculateForDate(
                2L, LocalDate.of(2026, 6, 10));

        DailySummaryResponse result =
                queryService.getDailySummary(
                        2L, LocalDate.of(2026, 6, 10));

        assertThat(result.getNutrition().getCarb().getTargetPct())
                .isNull();
        assertThat(result.getNutrition().getProtein().getTargetPct())
                .isNull();
        assertThat(result.getNutrition().getFat().getTargetPct())
                .isNull();
        assertThat(result.getBalanceScore()).isNull();
    }

    // 월 파라미터가 유효 범위를 벗어나면 잘못된 요청으로 처리한다.
    @Test
    @DisplayName("월 범위가 1~12가 아니면 INVALID_INPUT")
    void getMonthlySummary_invalidMonth_throwsInvalidInput() {
        assertThatThrownBy(() ->
                queryService.getMonthlySummary(1L, 2026, 13))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // 연도 파라미터가 유효 범위를 벗어나면 잘못된 요청으로 처리한다.
    @Test
    @DisplayName("월간 통계 연도 범위가 유효하지 않으면 INVALID_INPUT")
    void getMonthlySummary_invalidYear_throwsInvalidInput() {
        assertThatThrownBy(() ->
                queryService.getMonthlySummary(1L, 10_000, 6))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // 음식 순위 결과에 조회 순서대로 1부터 순위를 부여한다.
    @Test
    @DisplayName("음식 순위 조회 → 순위를 1부터 부여")
    void getTopFoods_assignsRanks() {
        insertFood(1L, "닭가슴살");
        insertFood(2L, "현미밥");
        insertMealItem(1L, 1L);
        insertMealItem(2L, 1L);
        insertMealItem(2L, 2L);

        TopFoodsResponse result =
                queryService.getTopFoods(1L, 2026, 6);

        assertThat(result.getItems())
                .extracting(
                        TopFoodItemResponse::getRank,
                        TopFoodItemResponse::getFoodId,
                        TopFoodItemResponse::getName,
                        TopFoodItemResponse::getMealCount)
                .containsExactly(
                        tuple(1, 1L, "닭가슴살", 2),
                        tuple(2, 2L, "현미밥", 1));
    }

    // 연결된 음식 항목이 없는 사용자는 빈 음식 순위 목록을 반환한다.
    @Test
    @DisplayName("음식 순위 없음 → 빈 목록")
    void getTopFoods_noFoodItems_returnsEmptyList() {
        TopFoodsResponse result =
                queryService.getTopFoods(2L, 2026, 6);

        assertThat(result.getItems()).isEmpty();
    }

    // 음식 순위 조회도 연도 파라미터를 검증한다.
    @Test
    @DisplayName("음식 순위 연도 범위가 유효하지 않으면 INVALID_INPUT")
    void getTopFoods_invalidYear_throwsInvalidInput() {
        assertThatThrownBy(() ->
                queryService.getTopFoods(1L, 10_000, 6))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // 식사 시간은 아침·점심·저녁 순서를 고정하고 빈 유형을 보정한다.
    @Test
    @DisplayName("식사 시간 조회 → 세 식사 유형과 빈값 보정")
    void getMealTimes_fillsMissingSlots() {
        MealTimesResponse result =
                queryService.getMealTimes(2L, 2026, 6);

        assertThat(result.getItems())
                .extracting(
                        MealTimeItemResponse::getSlot,
                        MealTimeItemResponse::getMealCount)
                .containsExactly(
                        tuple("breakfast", 0),
                        tuple("lunch", 1),
                        tuple("dinner", 0));
        assertThat(result.getItems().get(0).getAverageTime())
                .isNull();
        assertThat(result.getItems().get(1).getAverageTime())
                .isEqualTo(LocalTime.of(12, 30));
        assertThat(result.getItems().get(2).getAverageTime())
                .isNull();
    }

    // 저녁의 자정 전후 평균 분을 24시간 형식의 시각으로 변환한다.
    @Test
    @DisplayName("저녁 평균 시간 → 24시간 형식으로 변환")
    void getMealTimes_adjustedDinner_returnsMidnight() {
        insertMeal(
                20L,
                LocalDateTime.of(2026, 6, 10, 23, 0),
                "dinner",
                "done");
        insertMeal(
                21L,
                LocalDateTime.of(2026, 6, 11, 1, 0),
                "dinner",
                "done");

        MealTimesResponse result =
                queryService.getMealTimes(1L, 2026, 6);

        MealTimeItemResponse dinner = result.getItems().get(2);
        assertThat(dinner.getSlot()).isEqualTo("dinner");
        assertThat(dinner.getAverageTime())
                .isEqualTo(LocalTime.MIDNIGHT);
        assertThat(dinner.getMealCount()).isEqualTo(2);
    }

    // 식사 시간 조회도 연도 파라미터를 검증한다.
    @Test
    @DisplayName("식사 시간 연도 범위가 유효하지 않으면 INVALID_INPUT")
    void getMealTimes_invalidYear_throwsInvalidInput() {
        assertThatThrownBy(() ->
                queryService.getMealTimes(1L, 10_000, 6))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // 6개월 추이 검증용 일간 통계를 저장한다.
    private void insertDailySummary(
            LocalDate day,
            int kcal,
            Integer balanceScore) {
        jdbcTemplate.update(
                "INSERT INTO daily_summary "
                        + "(user_id, day, kcal_total, carb_g, "
                        + "protein_g, fat_g, balance_score) "
                        + "VALUES (1, ?, ?, 100, 50, 20, ?)",
                day, kcal, balanceScore);
    }

    // 6개월 추이 검증용 월간 통계를 저장한다.
    private void insertMonthlySummary(
            int year,
            int month,
            int kcal,
            Integer balanceScore) {
        jdbcTemplate.update(
                "INSERT INTO monthly_summary "
                        + "(user_id, year, month, kcal_total, carb_g, "
                        + "protein_g, fat_g, balance_score) "
                        + "VALUES (1, ?, ?, ?, 100, 50, 20, ?)",
                year, month, kcal, balanceScore);
    }

    // 음식 순위 서비스 테스트에 사용할 음식 마스터를 저장한다.
    private void insertFood(Long id, String name) {
        jdbcTemplate.update(
                "INSERT INTO food (id, food_code, name) "
                        + "VALUES (?, ?, ?)",
                id, "FOOD-" + id, name);
    }

    // 음식 순위 서비스 테스트에 사용할 음식 항목을 저장한다.
    private void insertMealItem(Long mealEntryId, Long foodId) {
        jdbcTemplate.update(
                "INSERT INTO meal_food_item "
                        + "(meal_entry_id, food_id, name) "
                        + "VALUES (?, ?, '테스트 음식')",
                mealEntryId, foodId);
    }

    // 식사 시간 서비스 테스트에 사용할 식사 기록을 저장한다.
    private void insertMeal(
            Long id,
            LocalDateTime eatenAt,
            String slot,
            String status) {
        jdbcTemplate.update(
                "INSERT INTO meal_entry "
                        + "(id, user_id, eaten_at, slot, status) "
                        + "VALUES (?, 1, ?, ?, ?)",
                id, eatenAt, slot, status);
    }
}
