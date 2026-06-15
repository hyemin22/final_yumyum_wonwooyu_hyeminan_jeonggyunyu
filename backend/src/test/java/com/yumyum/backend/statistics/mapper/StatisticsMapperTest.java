package com.yumyum.backend.statistics.mapper;

import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.domain.MonthlySummary;
import com.yumyum.backend.statistics.domain.WeeklySummary;
import com.yumyum.backend.statistics.query.NutritionAggregate;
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
import java.util.List;

import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.assertThat;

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

    // 분석 완료 식사만 합산하며 snack과 custom 식사도 일간 합계에 포함한다.
    @Test
    @DisplayName("일간 원본 집계 → done만 포함하고 snack/custom 포함")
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

    // 동일 사용자와 날짜의 일간 통계를 중복 생성하지 않고 최신 값으로 갱신한다.
    @Test
    @DisplayName("일간 통계 upsert → 기존 행 갱신")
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

    // 주간 합계는 일간 합계를 더하고 null이 아닌 일간 점수만 평균낸다.
    @Test
    @DisplayName("주간 집계 → 일간 합계와 계산 가능한 점수 평균")
    void aggregateWeeklySummary_averagesNonNullScores() {
        statisticsMapper.upsertDailySummary(dailySummary(
                LocalDate.of(2026, 6, 8),
                1000, 100, 50, 20, 80));
        statisticsMapper.upsertDailySummary(dailySummary(
                LocalDate.of(2026, 6, 9),
                1200, 120, 60, 30, null));
        statisticsMapper.upsertDailySummary(dailySummary(
                LocalDate.of(2026, 6, 10),
                1400, 140, 70, 40, 100));

        WeeklySummary result = statisticsMapper.aggregateWeeklySummary(
                1L,
                LocalDate.of(2026, 6, 8),
                LocalDate.of(2026, 6, 15));

        assertThat(result.getKcalTotal()).isEqualTo(3600);
        assertThat(result.getBalanceScore()).isEqualTo(90);
    }

    // 월간 합계는 해당 월 범위의 일간 통계만 포함한다.
    @Test
    @DisplayName("월간 집계 → 요청 월의 일간 통계만 합산")
    void aggregateMonthlySummary_usesRequestedMonthOnly() {
        statisticsMapper.upsertDailySummary(dailySummary(
                LocalDate.of(2026, 5, 31),
                900, 90, 45, 20, 70));
        statisticsMapper.upsertDailySummary(dailySummary(
                LocalDate.of(2026, 6, 1),
                1000, 100, 50, 20, 80));
        statisticsMapper.upsertDailySummary(dailySummary(
                LocalDate.of(2026, 6, 30),
                1200, 120, 60, 30, 100));

        MonthlySummary result = statisticsMapper.aggregateMonthlySummary(
                1L,
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 7, 1));

        assertThat(result.getKcalTotal()).isEqualTo(2200);
        assertThat(result.getBalanceScore()).isEqualTo(90);
    }

    // 지정 날짜의 일간 통계를 사용자와 날짜 조건으로 조회한다.
    @Test
    @DisplayName("일간 통계 단건 조회 → 지정 사용자와 날짜 반환")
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

    // 기간별 일간 통계는 종료일을 제외하고 날짜순으로 반환한다.
    @Test
    @DisplayName("기간별 일간 통계 조회 → 범위 내 날짜순 반환")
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

    // 저장된 주간 통계를 사용자와 월요일 시작일 조건으로 조회한다.
    @Test
    @DisplayName("주간 통계 단건 조회 → 지정 주 반환")
    void findWeeklySummary_returnsRequestedSummary() {
        WeeklySummary summary = new WeeklySummary();
        summary.setUserId(1L);
        summary.setWeekStart(LocalDate.of(2026, 6, 8));
        summary.setKcalTotal(2200);
        summary.setCarbG(220);
        summary.setProteinG(110);
        summary.setFatG(50);
        summary.setBalanceScore(85);
        statisticsMapper.upsertWeeklySummary(summary);

        WeeklySummary result = statisticsMapper.findWeeklySummary(
                1L, LocalDate.of(2026, 6, 8));

        assertThat(result).isNotNull();
        assertThat(result.getKcalTotal()).isEqualTo(2200);
        assertThat(result.getBalanceScore()).isEqualTo(85);
    }

    // 저장된 월간 통계를 사용자와 연월 조건으로 조회한다.
    @Test
    @DisplayName("월간 통계 단건 조회 → 지정 연월 반환")
    void findMonthlySummary_returnsRequestedSummary() {
        statisticsMapper.upsertMonthlySummary(monthlySummary(
                2026, 6, 2200, 85));

        MonthlySummary result = statisticsMapper.findMonthlySummary(
                1L, 2026, 6);

        assertThat(result).isNotNull();
        assertThat(result.getKcalTotal()).isEqualTo(2200);
        assertThat(result.getBalanceScore()).isEqualTo(85);
    }

    // 월간 통계 범위 조회는 연도 경계를 넘어도 연월순으로 반환한다.
    @Test
    @DisplayName("월간 통계 범위 조회 → 연도 경계를 포함해 정렬")
    void findMonthlySummaries_crossYear_returnsInOrder() {
        statisticsMapper.upsertMonthlySummary(monthlySummary(
                2025, 11, 900, 70));
        statisticsMapper.upsertMonthlySummary(monthlySummary(
                2025, 12, 1000, 80));
        statisticsMapper.upsertMonthlySummary(monthlySummary(
                2026, 1, 1200, 90));
        statisticsMapper.upsertMonthlySummary(monthlySummary(
                2026, 2, 1300, 95));

        List<MonthlySummary> result =
                statisticsMapper.findMonthlySummaries(
                        1L, 202512, 202601);

        assertThat(result)
                .extracting(
                        MonthlySummary::getYear,
                        MonthlySummary::getMonth)
                .containsExactly(
                        tuple(2025, 12),
                        tuple(2026, 1));
    }

    // Mapper 테스트에 사용할 일간 통계 객체를 구성한다.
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

    // Mapper 테스트에 사용할 월간 통계 객체를 구성한다.
    private MonthlySummary monthlySummary(
            int year,
            int month,
            int kcal,
            Integer balanceScore) {
        MonthlySummary summary = new MonthlySummary();
        summary.setUserId(1L);
        summary.setYear(year);
        summary.setMonth(month);
        summary.setKcalTotal(kcal);
        summary.setCarbG(100);
        summary.setProteinG(50);
        summary.setFatG(20);
        summary.setBalanceScore(balanceScore);
        return summary;
    }
}
