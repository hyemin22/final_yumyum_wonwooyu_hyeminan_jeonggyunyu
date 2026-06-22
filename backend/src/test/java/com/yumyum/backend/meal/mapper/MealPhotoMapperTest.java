package com.yumyum.backend.meal.mapper;

import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.query.MealPhotoListQuery;
import com.yumyum.backend.meal.support.MealPhotoCursor;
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

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Sql(scripts = {
        "classpath:sql/meal-photo-mapper-schema.sql",
        "classpath:sql/meal-photo-mapper-data.sql"
})
class MealPhotoMapperTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("meal_photo_mapper_test")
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

    // done+사진 있는 끼니만 eaten_at 내림차순으로 조회한다(analyzing·사진없음·타인 제외).
    @Test
    @DisplayName("findPhotosByUser → done+사진만 최신순")
    void findPhotosByUser_onlyDoneWithPhoto() {
        assertThat(mealEntryMapper.findPhotosByUser(
                new MealPhotoListQuery(3L, null, 10)))
                .extracting(MealEntry::getId)
                .containsExactly(3L, 2L, 1L);
    }

    // (eatenAt, id) 복합 커서 조건이 적용된다.
    @Test
    @DisplayName("findPhotosByUser → 복합 커서 필터")
    void findPhotosByUser_cursor() {
        MealPhotoCursor cursor = new MealPhotoCursor();
        cursor.setEatenAt(LocalDateTime.of(2026, 6, 15, 19, 0));
        cursor.setId(3L);

        assertThat(mealEntryMapper.findPhotosByUser(
                new MealPhotoListQuery(3L, cursor, 10)))
                .extracting(MealEntry::getId)
                .containsExactly(2L, 1L);
    }

    // done+사진 있는 끼니만 센다.
    @Test
    @DisplayName("countPhotosByUser → done+사진만 합산")
    void countPhotosByUser_onlyDoneWithPhoto() {
        assertThat(mealEntryMapper.countPhotosByUser(3L)).isEqualTo(3L);
        assertThat(mealEntryMapper.countPhotosByUser(9L)).isEqualTo(1L);
    }
}
