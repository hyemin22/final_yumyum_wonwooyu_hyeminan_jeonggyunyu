package com.yumyum.backend.recipe.mapper;

import com.yumyum.backend.recipe.query.MyRecipeListItem;
import com.yumyum.backend.recipe.query.MyRecipeListQuery;
import com.yumyum.backend.recipe.support.MyRecipeCursor;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Sql(scripts = {
        "classpath:sql/my-recipe-mapper-schema.sql",
        "classpath:sql/my-recipe-mapper-data.sql"
})
class MyRecipeMapperTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("my_recipe_mapper_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private RecipeMapper recipeMapper;

    @Autowired
    private SavedRecipeMapper savedRecipeMapper;

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
    }

    // 업로더의 게시 완료(live)만 최신순으로 조회하고, 비-live(processing/review/failed)는 제외한다.
    @Test
    @DisplayName("findRecipesByUploader → 최신순 + live만 노출")
    void findRecipesByUploader_orderAndLiveOnly() {
        assertThat(recipeMapper.findRecipesByUploader(
                new MyRecipeListQuery(3L, "recent", null, 10)))
                .extracting(MyRecipeListItem::getId, MyRecipeListItem::getStatus)
                .containsExactly(
                        tuple(6L, "live"),
                        tuple(3L, "live"),
                        tuple(1L, "live"));
    }

    // 커서(createdAt, recipeId) 조건이 적용되고, 그 안에서도 live만 노출한다.
    @Test
    @DisplayName("findRecipesByUploader → 커서 필터")
    void findRecipesByUploader_cursor() {
        MyRecipeCursor cursor = new MyRecipeCursor();
        cursor.setSort("recent");
        cursor.setRecipeId(6L);
        cursor.setCreatedAt(java.time.LocalDateTime.of(2026, 6, 15, 10, 0));

        assertThat(recipeMapper.findRecipesByUploader(
                new MyRecipeListQuery(3L, "recent", cursor, 10)))
                .extracting(MyRecipeListItem::getId)
                .containsExactly(3L, 1L);
    }

    // 업로더 기준 총 개수는 목록과 동일하게 live만 센다(processing/review/failed 제외).
    @Test
    @DisplayName("countRecipesByUploader → live만 합산")
    void countRecipesByUploader_liveOnly() {
        assertThat(recipeMapper.countRecipesByUploader(3L)).isEqualTo(3L);
        assertThat(recipeMapper.countRecipesByUploader(9L)).isEqualTo(1L);
    }

    // 저장 개수는 목록과 동일하게 live 레시피만 센다(processing 저장은 제외).
    @Test
    @DisplayName("SavedRecipeMapper.countByUser → live 저장만 합산")
    void savedCountByUser_liveOnly() {
        assertThat(savedRecipeMapper.countByUser(3L)).isEqualTo(1L);
    }
}
