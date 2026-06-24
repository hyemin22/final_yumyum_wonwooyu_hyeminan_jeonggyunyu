package com.yumyum.backend.statistics.service;

import com.yumyum.backend.statistics.mapper.StatisticsMapper;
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

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Import({
        SummaryAggregationService.class,
        BalanceScoreCalculator.class
})
@Sql(scripts = {
        "classpath:sql/statistics-schema.sql",
        "classpath:sql/statistics-data.sql"
})
class SummaryAggregationServiceIntegrationTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("statistics_service_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private SummaryAggregationService aggregationService;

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

    // Recalculates one date and stores only the daily summary cache.
    @Test
    @DisplayName("Recalculate date creates daily summary")
    void recalculateForDate_createsDailySummary() {
        aggregationService.recalculateForDate(
                1L, LocalDate.of(2026, 6, 10));

        assertThat(queryInteger(
                "SELECT kcal_total FROM daily_summary "
                        + "WHERE user_id = 1 AND day = '2026-06-10'"))
                .isEqualTo(2000);
        assertThat(queryInteger(
                "SELECT balance_score FROM daily_summary "
                        + "WHERE user_id = 1 AND day = '2026-06-10'"))
                .isEqualTo(100);
    }

    // Deletes the daily summary when no analyzed meals remain for the date.
    @Test
    @DisplayName("Recalculate date deletes empty daily summary")
    void recalculateForDate_noDoneMeals_deletesDailySummary() {
        aggregationService.recalculateForDate(
                1L, LocalDate.of(2026, 6, 10));
        jdbcTemplate.update(
                "UPDATE meal_entry SET status = 'failed' "
                        + "WHERE user_id = 1 "
                        + "AND eaten_at >= '2026-06-10 00:00:00' "
                        + "AND eaten_at < '2026-06-11 00:00:00'");

        aggregationService.recalculateForDate(
                1L, LocalDate.of(2026, 6, 10));

        assertThat(queryInteger(
                "SELECT COUNT(*) FROM daily_summary WHERE user_id = 1"))
                .isZero();
    }

    // Stores nutrition totals and keeps balance score null when the user goal is incomplete.
    @Test
    @DisplayName("Recalculate without goal keeps balance score null")
    void recalculateForDate_withoutGoal_keepsScoreNull() {
        aggregationService.recalculateForDate(
                2L, LocalDate.of(2026, 6, 10));

        assertThat(queryInteger(
                "SELECT kcal_total FROM daily_summary "
                        + "WHERE user_id = 2 AND day = '2026-06-10'"))
                .isEqualTo(500);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT balance_score FROM daily_summary "
                        + "WHERE user_id = 2 AND day = '2026-06-10'",
                Integer.class))
                .isNull();
    }

    // Recalculates all analyzed meal dates after a user goal change.
    @Test
    @DisplayName("Recalculate user updates daily balance scores with current goal")
    void recalculateForUser_updatesScoresAfterGoalChange() {
        aggregationService.recalculateForDate(
                2L, LocalDate.of(2026, 6, 10));
        assertThat(jdbcTemplate.queryForObject(
                "SELECT balance_score FROM daily_summary "
                        + "WHERE user_id = 2 AND day = '2026-06-10'",
                Integer.class))
                .isNull();

        jdbcTemplate.update(
                "UPDATE users "
                        + "SET target_kcal = 500, "
                        + "macro_carb_pct = 48, "
                        + "macro_protein_pct = 24, "
                        + "macro_fat_pct = 28 "
                        + "WHERE id = 2");

        aggregationService.recalculateForUser(2L);

        assertThat(queryInteger(
                "SELECT balance_score FROM daily_summary "
                        + "WHERE user_id = 2 AND day = '2026-06-10'"))
                .isEqualTo(98);
    }

    // Queries a single integer result from test SQL.
    private Integer queryInteger(String sql) {
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }
}
