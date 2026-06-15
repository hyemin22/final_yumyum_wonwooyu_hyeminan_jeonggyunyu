package com.yumyum.backend.recipe.mapper;

import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recipe.query.RecipeListQuery;
import com.yumyum.backend.recipe.query.RecipeSearchQuery;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Sql(scripts = {
        "classpath:sql/recipe-mapper-schema.sql",
        "classpath:sql/recipe-mapper-data.sql"
})
class RecipeMapperTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("recipe_mapper_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private RecipeMapper recipeMapper;

    // Testcontainers가 실행한 MySQL 접속 정보를 테스트 데이터소스에 등록한다.
    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
    }

    // 단일 태그가 포함된 공개 레시피를 바인딩 오류 없이 조회한다.
    @Test
    @DisplayName("단일 태그 필터 → 해당 태그를 포함한 공개 레시피 조회")
    void findPublicRecipes_singleTag_returnsMatchingRecipes() {
        RecipeListQuery query = new RecipeListQuery(
                List.of("한식"), null, null,
                "latest", null, 20);

        List<RecipeListItem> result = recipeMapper.findPublicRecipes(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(3L, 2L, 1L);
    }

    // 선택한 모든 태그를 포함한 공개 레시피만 조회한다.
    @Test
    @DisplayName("복수 태그 필터 → 모든 태그를 포함한 공개 레시피만 조회")
    void findPublicRecipes_multipleTags_returnsRecipesContainingAllTags() {
        RecipeListQuery query = new RecipeListQuery(
                List.of("한식", "국물"), null, null,
                "latest", null, 20);

        List<RecipeListItem> result = recipeMapper.findPublicRecipes(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(2L, 1L);
    }

    // 제목 검색과 태그 필터를 함께 적용해 결과와 전체 개수를 조회한다.
    @Test
    @DisplayName("제목 검색과 태그 필터 → 목록과 전체 개수 정상 조회")
    void searchPublicRecipes_withTag_returnsMatchingRecipesAndCount() {
        RecipeSearchQuery query = new RecipeSearchQuery(
                "밥", List.of("한식"), null, null,
                "latest", null, 20);

        List<RecipeListItem> result =
                recipeMapper.searchPublicRecipes(query);
        long count = recipeMapper.countPublicRecipes(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(3L);
        assertThat(count).isEqualTo(1L);
    }
}
