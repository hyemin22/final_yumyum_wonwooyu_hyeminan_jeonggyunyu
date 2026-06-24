package com.yumyum.backend.meal.mapper;

import com.yumyum.backend.meal.domain.MealEntry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * findByUserAndDateRange — 분석 완료(done) 끼니만 반환하는지 검증한다 (이슈 #29).
 * failed · analyzing · uploaded · 타인 · 날짜 범위 밖 행은 모두 제외돼야 한다.
 */
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Sql(scripts = {
        "classpath:sql/meal-date-range-mapper-schema.sql",
        "classpath:sql/meal-date-range-mapper-data.sql"
})
class MealEntryDateRangeMapperTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("meal_date_range_mapper_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private MealEntryMapper mealEntryMapper;

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
    }

    private static final LocalDateTime START = LocalDateTime.of(2026, 6, 16, 0, 0);
    private static final LocalDateTime END   = LocalDateTime.of(2026, 6, 17, 0, 0);

    // failed · analyzing · uploaded 행은 같은 날짜·같은 사용자라도 반환하지 않는다(이슈 #29 버그 #1).
    @Test
    @DisplayName("findByUserAndDateRange → done 끼니만 반환, failed/analyzing/uploaded 제외")
    void findByUserAndDateRange_onlyDone() {
        List<MealEntry> result = mealEntryMapper.findByUserAndDateRange(1L, START, END);

        assertThat(result)
                .extracting(MealEntry::getId)
                .containsExactly(1L, 2L);

        assertThat(result)
                .allMatch(e -> "done".equals(e.getStatus()));
    }

    // 다른 사용자의 done 끼니는 포함되지 않는다.
    @Test
    @DisplayName("findByUserAndDateRange → 타인 끼니 제외")
    void findByUserAndDateRange_excludesOtherUser() {
        List<MealEntry> result = mealEntryMapper.findByUserAndDateRange(1L, START, END);

        assertThat(result)
                .extracting(MealEntry::getUserId)
                .doesNotContain(2L);
    }

    // 날짜 범위 밖(2026-06-15)의 done 끼니는 포함되지 않는다.
    @Test
    @DisplayName("findByUserAndDateRange → 날짜 범위 밖 끼니 제외")
    void findByUserAndDateRange_excludesOutOfRange() {
        List<MealEntry> result = mealEntryMapper.findByUserAndDateRange(1L, START, END);

        assertThat(result)
                .extracting(MealEntry::getId)
                .doesNotContain(7L);
    }

    // 해당 날짜에 done 끼니가 없으면 빈 목록을 반환한다.
    @Test
    @DisplayName("findByUserAndDateRange → 결과 없으면 빈 목록")
    void findByUserAndDateRange_emptyWhenNoDone() {
        LocalDateTime otherStart = LocalDateTime.of(2026, 6, 18, 0, 0);
        LocalDateTime otherEnd   = LocalDateTime.of(2026, 6, 19, 0, 0);

        List<MealEntry> result = mealEntryMapper.findByUserAndDateRange(1L, otherStart, otherEnd);

        assertThat(result).isEmpty();
    }
}
