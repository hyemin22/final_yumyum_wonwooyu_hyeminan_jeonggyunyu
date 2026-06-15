package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.common.storage.PhotoValidator;
import com.yumyum.backend.meal.dto.AddMealItemRequest;
import com.yumyum.backend.meal.dto.UpdateMealItemRequest;
import com.yumyum.backend.statistics.service.SummaryAggregationService;
import com.yumyum.backend.statistics.support.BalanceScoreCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@MybatisTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Import({
        MealService.class,
        SummaryAggregationService.class,
        BalanceScoreCalculator.class
})
@Sql(scripts = "classpath:sql/statistics-schema.sql")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class MealStatisticsIntegrationTest {

    private static final ZoneId SEOUL_ZONE =
            ZoneId.of("Asia/Seoul");

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("meal_statistics_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private MealService mealService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private PhotoStorage photoStorage;

    @MockitoBean
    private PhotoValidator photoValidator;

    @MockitoBean
    private MealAnalysisService mealAnalysisService;

    // Testcontainers MySQL 접속 정보를 테스트 데이터소스에 등록한다.
    @DynamicPropertySource
    static void configureDatasource(
            DynamicPropertyRegistry registry) {
        registry.add(
                "spring.datasource.url",
                MYSQL::getJdbcUrl);
        registry.add(
                "spring.datasource.username",
                MYSQL::getUsername);
        registry.add(
                "spring.datasource.password",
                MYSQL::getPassword);
        registry.add(
                "spring.datasource.driver-class-name",
                MYSQL::getDriverClassName);
    }

    // 각 테스트에 서울 기준 오늘 식사와 기준 음식을 준비한다.
    @BeforeEach
    void setUpCurrentMeal() {
        LocalDate today = LocalDate.now(SEOUL_ZONE);

        jdbcTemplate.update(
                """
                INSERT INTO users (
                    id, nickname, target_kcal,
                    macro_carb_pct, macro_protein_pct, macro_fat_pct,
                    is_onboarded
                )
                VALUES (1, '테스트 사용자', 2000, 50, 25, 25, TRUE)
                """);
        jdbcTemplate.update(
                """
                INSERT INTO food (
                    id, food_code, name, kcal,
                    carb_g, protein_g, fat_g, source
                )
                VALUES (
                    100, 'TEST-100', '테스트 음식',
                    200, 30, 10, 5, 'normal'
                )
                """);
        jdbcTemplate.update(
                """
                INSERT INTO meal_entry (
                    id, user_id, eaten_at, slot, status,
                    kcal, carb_g, protein_g, fat_g
                )
                VALUES (
                    100, 1, ?, 'lunch', 'done',
                    0, 0, 0, 0
                )
                """,
                today.atTime(12, 0));
    }

    @Test
    @DisplayName("음식 추가 후 식사 합계와 일간·주간·월간 summary를 갱신한다")
    void addItem_updatesMealAndSummaries() {
        addFoodItem();

        assertThat(queryInteger(
                "SELECT kcal FROM meal_entry WHERE id = 100"))
                .isEqualTo(200);
        assertSummaryKcal(200);
    }

    @Test
    @DisplayName("음식 수정 후 변경된 영양 합계로 summary를 갱신한다")
    void updateItem_updatesMealAndSummaries() {
        Long itemId = addFoodItem();
        UpdateMealItemRequest request =
                new UpdateMealItemRequest();
        request.setGrams(200f);

        mealService.updateItem(1L, 100L, itemId, request);

        assertThat(queryInteger(
                "SELECT kcal FROM meal_entry WHERE id = 100"))
                .isEqualTo(400);
        assertSummaryKcal(400);
    }

    @Test
    @DisplayName("음식 삭제 후 남은 음식 기준으로 summary를 갱신한다")
    void deleteItem_updatesMealAndSummaries() {
        Long firstItemId = addFoodItem();
        addFoodItem();

        mealService.deleteItem(1L, 100L, firstItemId);

        assertThat(queryInteger(
                "SELECT kcal FROM meal_entry WHERE id = 100"))
                .isEqualTo(200);
        assertSummaryKcal(200);
    }

    @Test
    @DisplayName("마지막 식사를 삭제하면 관련 summary를 모두 삭제한다")
    void deleteLastMeal_deletesSummaries() {
        addFoodItem();

        mealService.deleteMeal(1L, 100L);

        LocalDate today = LocalDate.now(SEOUL_ZONE);
        assertThat(queryInteger(
                """
                SELECT COUNT(*)
                FROM daily_summary
                WHERE user_id = 1 AND day = '%s'
                """.formatted(today)))
                .isZero();
        assertThat(queryInteger(
                """
                SELECT COUNT(*)
                FROM weekly_summary
                WHERE user_id = 1 AND week_start = '%s'
                """.formatted(weekStart(today))))
                .isZero();
        assertThat(queryInteger(
                """
                SELECT COUNT(*)
                FROM monthly_summary
                WHERE user_id = 1 AND year = %d AND month = %d
                """.formatted(
                        today.getYear(),
                        today.getMonthValue())))
                .isZero();
    }

    @Test
    @DisplayName("통계 재집계 실패 시 음식 추가와 식사 합계를 함께 롤백한다")
    void addItem_rollsBackWhenAggregationFails() {
        jdbcTemplate.execute("DROP TABLE daily_summary");
        AddMealItemRequest request = foodItemRequest();

        assertThatThrownBy(() ->
                mealService.addItem(1L, 100L, request))
                .isInstanceOf(RuntimeException.class);

        assertThat(queryInteger(
                """
                SELECT COUNT(*)
                FROM meal_food_item
                WHERE meal_entry_id = 100
                """))
                .isZero();
        assertThat(queryInteger(
                "SELECT kcal FROM meal_entry WHERE id = 100"))
                .isZero();
    }

    // 100g짜리 기준 음식을 현재 식사에 추가하고 생성된 항목 ID를 반환한다.
    private Long addFoodItem() {
        mealService.addItem(1L, 100L, foodItemRequest());
        return jdbcTemplate.queryForObject(
                """
                SELECT MAX(id)
                FROM meal_food_item
                WHERE meal_entry_id = 100
                """,
                Long.class);
    }

    // 테스트용 음식 추가 요청을 생성한다.
    private AddMealItemRequest foodItemRequest() {
        AddMealItemRequest request = new AddMealItemRequest();
        request.setFoodId(100L);
        request.setName("테스트 음식");
        request.setGrams(100f);
        return request;
    }

    // 현재 날짜의 일간·주간·월간 열량 합계를 검증한다.
    private void assertSummaryKcal(int expectedKcal) {
        LocalDate today = LocalDate.now(SEOUL_ZONE);
        assertThat(queryInteger(
                """
                SELECT kcal_total
                FROM daily_summary
                WHERE user_id = 1 AND day = '%s'
                """.formatted(today)))
                .isEqualTo(expectedKcal);
        assertThat(queryInteger(
                """
                SELECT kcal_total
                FROM weekly_summary
                WHERE user_id = 1 AND week_start = '%s'
                """.formatted(weekStart(today))))
                .isEqualTo(expectedKcal);
        assertThat(queryInteger(
                """
                SELECT kcal_total
                FROM monthly_summary
                WHERE user_id = 1 AND year = %d AND month = %d
                """.formatted(
                        today.getYear(),
                        today.getMonthValue())))
                .isEqualTo(expectedKcal);
    }

    // 지정 날짜가 포함된 주의 월요일을 반환한다.
    private LocalDate weekStart(LocalDate date) {
        return date.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    // 단일 정수 SQL 결과를 조회한다.
    private Integer queryInteger(String sql) {
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }
}
