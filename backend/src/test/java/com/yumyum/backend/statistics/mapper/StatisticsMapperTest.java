package com.yumyum.backend.statistics.mapper;

import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.query.MealTimeAggregate;
import com.yumyum.backend.statistics.query.NutritionAggregate;
import com.yumyum.backend.statistics.query.TopFoodAggregate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Sql(scripts = {
        "classpath:sql/statistics-schema.sql",
        "classpath:sql/statistics-data.sql"
})
class StatisticsMapperTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("statistics_mapper_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private StatisticsMapper statisticsMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Testcontainers MySQL connection properties are registered for the test datasource.
    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add(
                "spring.datasource.driver-class-name",
                MYSQL::getDriverClassName);
    }

    // Aggregates only analyzed meals and includes snack/custom slots in daily nutrition totals.
    @Test
    @DisplayName("Daily aggregate includes done meals and snack/custom slots")
    void aggregateDailyMeals_doneOnly_includesSnackAndCustom() {
        NutritionAggregate result = statisticsMapper.aggregateDailyMeals(
                1L,
                LocalDate.of(2026, 6, 10).atStartOfDay(),
                LocalDate.of(2026, 6, 11).atStartOfDay());

        assertThat(result.getMealCount()).isEqualTo(4);
        assertThat(result.getKcalTotal()).isEqualTo(2000);
        assertThat(result.getCarbG()).isEqualTo(250f);
        assertThat(result.getProteinG()).isEqualTo(125f);
        assertThat(result.getFatG()).isEqualTo(55.5f);
    }

    // Finds distinct dates that have at least one analyzed meal.
    @Test
    @DisplayName("Done meal dates are returned without duplicates")
    void findDoneMealDates_returnsDistinctDoneDates() {
        List<LocalDate> result = statisticsMapper.findDoneMealDates(1L);

        assertThat(result).containsExactly(
                LocalDate.of(2026, 6, 10),
                LocalDate.of(2026, 6, 11));
    }

    // Updates an existing daily summary row instead of creating a duplicate.
    @Test
    @DisplayName("Daily summary upsert updates existing row")
    void upsertDailySummary_existingRow_updatesValues() {
        DailySummary summary = dailySummary(
                LocalDate.of(2026, 6, 10),
                2000, 250f, 125f, 55.5f, 100);
        statisticsMapper.upsertDailySummary(summary);

        summary.setKcalTotal(1800);
        summary.setBalanceScore(85);
        statisticsMapper.upsertDailySummary(summary);

        Integer rowCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM daily_summary "
                        + "WHERE user_id = 1 AND day = '2026-06-10'",
                Integer.class);
        Integer kcal = jdbcTemplate.queryForObject(
                "SELECT kcal_total FROM daily_summary "
                        + "WHERE user_id = 1 AND day = '2026-06-10'",
                Integer.class);
        Integer score = jdbcTemplate.queryForObject(
                "SELECT balance_score FROM daily_summary "
                        + "WHERE user_id = 1 AND day = '2026-06-10'",
                Integer.class);

        assertThat(rowCount).isEqualTo(1);
        assertThat(kcal).isEqualTo(1800);
        assertThat(score).isEqualTo(85);
    }

    // Finds one daily summary by user and date.
    @Test
    @DisplayName("Daily summary lookup returns requested day")
    void findDailySummary_returnsRequestedSummary() {
        statisticsMapper.upsertDailySummary(dailySummary(
                LocalDate.of(2026, 6, 10),
                1000, 100, 50, 20, 80));

        DailySummary result = statisticsMapper.findDailySummary(
                1L, LocalDate.of(2026, 6, 10));

        assertThat(result).isNotNull();
        assertThat(result.getKcalTotal()).isEqualTo(1000);
        assertThat(result.getBalanceScore()).isEqualTo(80);
    }

    // Finds daily summaries in an inclusive start and exclusive end range.
    @Test
    @DisplayName("Daily summary range lookup returns days in order")
    void findDailySummaries_returnsRequestedRangeInOrder() {
        statisticsMapper.upsertDailySummary(dailySummary(
                LocalDate.of(2026, 6, 9),
                900, 90, 45, 20, 70));
        statisticsMapper.upsertDailySummary(dailySummary(
                LocalDate.of(2026, 6, 10),
                1000, 100, 50, 20, 80));
        statisticsMapper.upsertDailySummary(dailySummary(
                LocalDate.of(2026, 6, 12),
                1200, 120, 60, 30, 90));
        statisticsMapper.upsertDailySummary(dailySummary(
                LocalDate.of(2026, 6, 13),
                1300, 130, 65, 35, 95));

        List<DailySummary> result =
                statisticsMapper.findDailySummaries(
                        1L,
                        LocalDate.of(2026, 6, 10),
                        LocalDate.of(2026, 6, 13));

        assertThat(result)
                .extracting(DailySummary::getDay)
                .containsExactly(
                        LocalDate.of(2026, 6, 10),
                        LocalDate.of(2026, 6, 12));
    }

    // Counts the same food only once per meal for top food ranking.
    @Test
    @DisplayName("Top foods count distinct meals per food")
    void findTopFoods_countsDistinctMeals() {
        insertFood(1L, "kimchi");
        insertFood(2L, "rice");
        insertMealItem(1L, 1L);
        insertMealItem(1L, 1L);
        insertMealItem(2L, 1L);
        insertMealItem(2L, 2L);

        List<TopFoodAggregate> result =
                statisticsMapper.findTopFoods(
                        1L,
                        LocalDateTime.of(2026, 6, 1, 0, 0),
                        LocalDateTime.of(2026, 7, 1, 0, 0));

        assertThat(result)
                .extracting(
                        TopFoodAggregate::getFoodId,
                        TopFoodAggregate::getName,
                        TopFoodAggregate::getMealCount)
                .containsExactly(
                        tuple(1L, "kimchi", 2),
                        tuple(2L, "rice", 1));
    }

    // Excludes meal items that are not linked to a food master row.
    @Test
    @DisplayName("Top foods excludes items without food id")
    void findTopFoods_excludesItemsWithoutFoodId() {
        insertMealItemWithoutFoodId(1L, "AI food");

        List<TopFoodAggregate> result =
                statisticsMapper.findTopFoods(
                        1L,
                        LocalDateTime.of(2026, 6, 1, 0, 0),
                        LocalDateTime.of(2026, 7, 1, 0, 0));

        assertThat(result).isEmpty();
    }

    // Returns at most five top foods and sorts ties by name.
    @Test
    @DisplayName("Top foods limits five and sorts ties by name")
    void findTopFoods_limitsFiveAndSortsTiesByName() {
        for (long id = 1; id <= 6; id++) {
            insertFood(id, "food" + (char) ('A' + id - 1));
            insertMealItem(1L, id);
        }

        List<TopFoodAggregate> result =
                statisticsMapper.findTopFoods(
                        1L,
                        LocalDateTime.of(2026, 6, 1, 0, 0),
                        LocalDateTime.of(2026, 7, 1, 0, 0));

        assertThat(result)
                .extracting(TopFoodAggregate::getName)
                .containsExactly(
                        "foodA", "foodB", "foodC", "foodD", "foodE");
    }

    // Aggregates meal times only for done breakfast, lunch, and dinner meals.
    @Test
    @DisplayName("Meal times exclude snack, custom, and failed meals")
    void aggregateMealTimes_usesDoneMainSlotsOnly() {
        List<MealTimeAggregate> result =
                statisticsMapper.aggregateMealTimes(
                        1L,
                        LocalDateTime.of(2026, 6, 1, 0, 0),
                        LocalDateTime.of(2026, 7, 1, 0, 0));

        assertThat(result)
                .extracting(
                        MealTimeAggregate::getSlot,
                        MealTimeAggregate::getMealCount)
                .containsExactlyInAnyOrder(
                        tuple("breakfast", 2),
                        tuple("lunch", 1));
    }

    // Treats early-morning dinner records as the previous dinner window for averaging.
    @Test
    @DisplayName("Meal times adjust early dinner time")
    void aggregateMealTimes_adjustsEarlyDinnerTime() {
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

        MealTimeAggregate dinner =
                statisticsMapper.aggregateMealTimes(
                                1L,
                                LocalDateTime.of(2026, 6, 1, 0, 0),
                                LocalDateTime.of(2026, 7, 1, 0, 0))
                        .stream()
                        .filter(item ->
                                item.getSlot().equals("dinner"))
                        .findFirst()
                        .orElseThrow();

        assertThat(dinner.getAverageMinute()).isEqualTo(1440);
        assertThat(dinner.getMealCount()).isEqualTo(2);
    }

    // Builds a daily summary entity used by mapper tests.
    private DailySummary dailySummary(
            LocalDate day,
            int kcal,
            float carbG,
            float proteinG,
            float fatG,
            Integer balanceScore) {
        DailySummary summary = new DailySummary();
        summary.setUserId(1L);
        summary.setDay(day);
        summary.setKcalTotal(kcal);
        summary.setCarbG(carbG);
        summary.setProteinG(proteinG);
        summary.setFatG(fatG);
        summary.setBalanceScore(balanceScore);
        return summary;
    }

    // Inserts a food master row used by top food ranking tests.
    private void insertFood(Long id, String name) {
        jdbcTemplate.update(
                "INSERT INTO food (id, food_code, name) "
                        + "VALUES (?, ?, ?)",
                id, "FOOD-" + id, name);
    }

    // Inserts a food-linked meal item used by top food ranking tests.
    private void insertMealItem(Long mealEntryId, Long foodId) {
        jdbcTemplate.update(
                "INSERT INTO meal_food_item "
                        + "(meal_entry_id, food_id, name) "
                        + "VALUES (?, ?, 'test food')",
                mealEntryId, foodId);
    }

    // Inserts an AI-estimated meal item without a food master link.
    private void insertMealItemWithoutFoodId(
            Long mealEntryId,
            String name) {
        jdbcTemplate.update(
                "INSERT INTO meal_food_item "
                        + "(meal_entry_id, food_id, name, is_ai_estimated) "
                        + "VALUES (?, NULL, ?, TRUE)",
                mealEntryId, name);
    }

    // Inserts a meal entry used by meal time tests.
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
