package com.yumyum.backend.recipe.mapper;

import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recipe.query.RecipeListQuery;
import com.yumyum.backend.recipe.query.RecipeSearchQuery;
import com.yumyum.backend.recipe.support.RecipeCursor;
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

    // 선택한 난이도 중 하나와 일치하는 공개 레시피를 조회한다.
    @Test
    @DisplayName("복수 난이도 필터 → 선택한 난이도 중 하나와 일치하는 레시피 조회")
    void findPublicRecipes_multipleDifficulties_returnsMatchingRecipes() {
        RecipeListQuery query = new RecipeListQuery(
                null, List.of("easy", "hard"), null,
                "latest", null, 20);

        List<RecipeListItem> result = recipeMapper.findPublicRecipes(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(8L, 7L, 5L, 3L, 1L);
    }

    // 최대 조리시간 이하이며 조리시간이 존재하는 공개 레시피를 조회한다.
    @Test
    @DisplayName("최대 조리시간 필터 → 기준 시간 이하 레시피만 조회")
    void findPublicRecipes_maxMinutes_returnsRecipesWithinLimit() {
        RecipeListQuery query = new RecipeListQuery(
                null, null, 30,
                "latest", null, 20);

        List<RecipeListItem> result = recipeMapper.findPublicRecipes(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(7L, 3L, 2L, 1L);
    }

    // 생성일과 ID로 구성된 최신순 복합 커서 이후 레시피를 조회한다.
    @Test
    @DisplayName("최신순 복합 커서 → 동일 생성일의 다음 ID부터 조회")
    void findPublicRecipes_latestCursor_returnsNextRecipes() {
        RecipeCursor cursor = latestCursor(
                5L, LocalDateTime.of(2026, 6, 3, 0, 0));

        RecipeListQuery query = new RecipeListQuery(
                null, null, null,
                "latest", cursor, 20);

        List<RecipeListItem> result = recipeMapper.findPublicRecipes(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(3L, 2L, 1L);
    }

    // 저장 수와 ID로 구성된 인기순 복합 커서 이후 레시피를 조회한다.
    @Test
    @DisplayName("저장 많은 순 복합 커서 → 동일 저장 수의 다음 ID부터 조회")
    void findPublicRecipes_popularCursor_returnsNextRecipes() {
        RecipeCursor cursor = popularCursor(6L, 20);

        RecipeListQuery query = new RecipeListQuery(
                null, null, null,
                "popular", cursor, 20);

        List<RecipeListItem> result = recipeMapper.findPublicRecipes(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(3L, 2L, 8L, 1L, 5L);
    }

    // 조리시간과 ID로 구성된 조리시간순 복합 커서 이후 레시피를 조회한다.
    @Test
    @DisplayName("조리시간순 복합 커서 → 긴 조리시간과 null 구간까지 조회")
    void findPublicRecipes_shortestCursor_returnsNextRecipes() {
        RecipeCursor cursor = shortestCursor(3L, 30);

        RecipeListQuery query = new RecipeListQuery(
                null, null, null,
                "shortest", cursor, 20);

        List<RecipeListItem> result = recipeMapper.findPublicRecipes(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(2L, 5L, 8L, 6L);
    }

    // 조리시간이 없는 구간에서는 ID 커서 이후의 null 항목만 조회한다.
    @Test
    @DisplayName("조리시간 null 구간 커서 → 다음 null 레시피만 조회")
    void findPublicRecipes_shortestNullCursor_returnsNextNullRecipes() {
        RecipeCursor cursor = shortestCursor(8L, null);

        RecipeListQuery query = new RecipeListQuery(
                null, null, null,
                "shortest", cursor, 20);

        List<RecipeListItem> result = recipeMapper.findPublicRecipes(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(6L);
    }

    // 최신순 테스트에 사용할 생성일·ID 복합 커서를 생성한다.
    private RecipeCursor latestCursor(Long id, LocalDateTime createdAt) {
        RecipeCursor cursor = new RecipeCursor();
        cursor.setSort("latest");
        cursor.setId(id);
        cursor.setCreatedAt(createdAt);
        return cursor;
    }

    // 인기순 테스트에 사용할 저장 수·ID 복합 커서를 생성한다.
    private RecipeCursor popularCursor(Long id, Integer saveCount) {
        RecipeCursor cursor = new RecipeCursor();
        cursor.setSort("popular");
        cursor.setId(id);
        cursor.setSaveCount(saveCount);
        return cursor;
    }

    // 조리시간순 테스트에 사용할 조리시간·ID 복합 커서를 생성한다.
    private RecipeCursor shortestCursor(Long id, Integer cookMinutes) {
        RecipeCursor cursor = new RecipeCursor();
        cursor.setSort("shortest");
        cursor.setId(id);
        cursor.setCookMinutes(cookMinutes);
        return cursor;
    }
}
