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

    // Testcontainers가 실행한 MySQL 접속 정보를 테스트 데이터소스에 등록한다.
    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add(
                "spring.datasource.driver-class-name",
                MYSQL::getDriverClassName);
    }

    // 날짜 재집계 한 번으로 일간과 해당 주·월 통계를 함께 생성한다.
    @Test
    @DisplayName("날짜 재집계 → 일간·주간·월간 summary 생성")
    void recalculateForDate_createsDailyWeeklyMonthlySummaries() {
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
        assertThat(queryInteger(
                "SELECT kcal_total FROM weekly_summary "
                        + "WHERE user_id = 1 "
                        + "AND week_start = '2026-06-08'"))
                .isEqualTo(2000);
        assertThat(queryInteger(
                "SELECT kcal_total FROM monthly_summary "
                        + "WHERE user_id = 1 AND year = 2026 AND month = 6"))
                .isEqualTo(2000);
    }

    // 완료 식사가 사라진 날짜는 일간 행과 비어 있는 주·월 행을 모두 삭제한다.
    @Test
    @DisplayName("완료 식사 없음 → 일간·주간·월간 summary 삭제")
    void recalculateForDate_noDoneMeals_deletesSummaries() {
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
        assertThat(queryInteger(
                "SELECT COUNT(*) FROM weekly_summary WHERE user_id = 1"))
                .isZero();
        assertThat(queryInteger(
                "SELECT COUNT(*) FROM monthly_summary WHERE user_id = 1"))
                .isZero();
    }

    // 목표가 없는 사용자의 영양 합계는 저장하되 균형 점수는 null로 유지한다.
    @Test
    @DisplayName("목표 미설정 사용자 → 합계 저장, balance_score null")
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

    // 목표 변경 후 사용자의 모든 완료 식사 날짜 점수를 새 목표 기준으로 갱신한다.
    @Test
    @DisplayName("사용자 전체 재집계 → 새 목표 기준 balance_score 갱신")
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
                .isEqualTo(99);
        assertThat(queryInteger(
                "SELECT balance_score FROM weekly_summary "
                        + "WHERE user_id = 2 "
                        + "AND week_start = '2026-06-08'"))
                .isEqualTo(99);
        assertThat(queryInteger(
                "SELECT balance_score FROM monthly_summary "
                        + "WHERE user_id = 2 AND year = 2026 AND month = 6"))
                .isEqualTo(99);
    }

    // 테스트 SQL의 단일 정수 결과를 조회한다.
    private Integer queryInteger(String sql) {
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }
}
