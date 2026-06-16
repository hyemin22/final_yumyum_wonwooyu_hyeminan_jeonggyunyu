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

import java.time.LocalDate;
import java.time.ZoneId;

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

    // Testcontainers MySQL connection properties are registered for the test datasource.
    @DynamicPropertySource
    static void configureDatasource(
            DynamicPropertyRegistry registry) {
        registry.add(
                "spring.datasource.url",
                MYSQL::getJdbcUrl);
        registry.add(
                "spring.datasource.username", MYSQL::getUsername);
        registry.add(
                "spring.datasource.password", MYSQL::getPassword);
        registry.add(
                "spring.datasource.driver-class-name",
                MYSQL::getDriverClassName);
    }

    // Prepares one current-day meal and one food master row for each test.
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
                VALUES (1, 'test-user', 2000, 50, 25, 25, TRUE)
                """);
        jdbcTemplate.update(
                """
                INSERT INTO food (
                    id, food_code, name, kcal,
                    carb_g, protein_g, fat_g, source
                )
                VALUES (
                    100, 'TEST-100', 'test-food',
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
    @DisplayName("Add item updates meal totals and daily summary")
    void addItem_updatesMealAndDailySummary() {
        addFoodItem();

        assertThat(queryInteger(
                "SELECT kcal FROM meal_entry WHERE id = 100"))
                .isEqualTo(200);
        assertSummaryKcal(200);
    }

    @Test
    @DisplayName("Update item updates meal totals and daily summary")
    void updateItem_updatesMealAndDailySummary() {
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
    @DisplayName("Delete item updates meal totals and daily summary")
    void deleteItem_updatesMealAndDailySummary() {
        Long firstItemId = addFoodItem();
        addFoodItem();

        mealService.deleteItem(1L, 100L, firstItemId);

        assertThat(queryInteger(
                "SELECT kcal FROM meal_entry WHERE id = 100"))
                .isEqualTo(200);
        assertSummaryKcal(200);
    }

    @Test
    @DisplayName("Delete last meal removes daily summary")
    void deleteLastMeal_deletesDailySummary() {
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
    }

    @Test
    @DisplayName("Aggregation failure rolls back added item and meal totals")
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

    // Adds the test food to the current meal and returns the created item id.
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

    // Builds a food item request for the 100g test food.
    private AddMealItemRequest foodItemRequest() {
        AddMealItemRequest request = new AddMealItemRequest();
        request.setFoodId(100L);
        request.setName("test-food");
        request.setGrams(100f);
        return request;
    }

    // Verifies the current date's daily summary kcal total.
    private void assertSummaryKcal(int expectedKcal) {
        LocalDate today = LocalDate.now(SEOUL_ZONE);
        assertThat(queryInteger(
                """
                SELECT kcal_total
                FROM daily_summary
                WHERE user_id = 1 AND day = '%s'
                """.formatted(today)))
                .isEqualTo(expectedKcal);
    }

    // Queries a single integer result from test SQL.
    private Integer queryInteger(String sql) {
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }
}
