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

    // 업로더 기준으로 모든 status를 id 내림차순으로 조회하고 status를 매핑한다.
    @Test
    @DisplayName("findRecipesByUploader → 최신순 + 모든 status 매핑")
    void findRecipesByUploader_orderAndAllStatuses() {
        assertThat(recipeMapper.findRecipesByUploader(
                new MyRecipeListQuery(3L, null, 10)))
                .extracting(MyRecipeListItem::getId, MyRecipeListItem::getStatus)
                .containsExactly(
                        tuple(4L, "failed"),
                        tuple(3L, "live"),
                        tuple(2L, "review"),
                        tuple(1L, "processing"));
    }

    // 커서(recipeId 미만) 조건이 적용된다.
    @Test
    @DisplayName("findRecipesByUploader → 커서 필터")
    void findRecipesByUploader_cursor() {
        MyRecipeCursor cursor = new MyRecipeCursor();
        cursor.setRecipeId(3L);

        assertThat(recipeMapper.findRecipesByUploader(
                new MyRecipeListQuery(3L, cursor, 10)))
                .extracting(MyRecipeListItem::getId)
                .containsExactly(2L, 1L);
    }

    // 업로더 기준 총 개수는 status와 무관하게 전부 센다.
    @Test
    @DisplayName("countRecipesByUploader → 모든 status 합산")
    void countRecipesByUploader_countsAll() {
        assertThat(recipeMapper.countRecipesByUploader(3L)).isEqualTo(4L);
        assertThat(recipeMapper.countRecipesByUploader(9L)).isEqualTo(1L);
    }

    // 저장 개수는 목록과 동일하게 live 레시피만 센다(processing 저장은 제외).
    @Test
    @DisplayName("SavedRecipeMapper.countByUser → live 저장만 합산")
    void savedCountByUser_liveOnly() {
        assertThat(savedRecipeMapper.countByUser(3L)).isEqualTo(1L);
    }
}
