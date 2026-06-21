package com.yumyum.backend.recipe.mapper;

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

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * 레시피 삭제(recipe-import 재시도 시 deleteRecipe 포함) 시, 채팅 세션이 있어도
 * FK 위반 없이 함께 정리되는지 실제 MySQL FK 제약으로 검증한다.
 * chat_session.recipe_id에 ON DELETE CASCADE가 빠져있던 회귀를 막기 위한 테스트.
 */
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Sql(scripts = "classpath:sql/chat-session-cascade-schema.sql")
class RecipeChatSessionCascadeTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("recipe_chat_cascade_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private RecipeMapper recipeMapper;

    @Autowired
    private DataSource dataSource;

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
    }

    // 레시피에 연결된 채팅 세션이 있어도 deleteRecipe가 FK 위반 없이 성공하고,
    // chat_session 행도 cascade로 함께 제거된다.
    @Test
    @DisplayName("채팅 세션이 있는 레시피도 deleteRecipe가 FK 위반 없이 성공 + 세션도 cascade 삭제")
    void deleteRecipe_withExistingChatSession_cascadesSuccessfully() {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.update("INSERT INTO users (id, nickname) VALUES (1, '냠냠이')");
        jdbc.update("INSERT INTO recipe (id, title, source, source_url, status) "
                + "VALUES (1, '제목', 'youtube', 'https://youtube.com/watch?v=cascade', 'processing')");
        jdbc.update("INSERT INTO chat_session (id, user_id, recipe_id) VALUES (1, 1, 1)");

        assertThatCode(() -> recipeMapper.deleteRecipe(1L)).doesNotThrowAnyException();

        Integer recipeCount = jdbc.queryForObject("SELECT COUNT(*) FROM recipe WHERE id = 1", Integer.class);
        Integer sessionCount = jdbc.queryForObject("SELECT COUNT(*) FROM chat_session WHERE recipe_id = 1", Integer.class);
        assertThat(recipeCount).isZero();
        assertThat(sessionCount).isZero();
    }
}
