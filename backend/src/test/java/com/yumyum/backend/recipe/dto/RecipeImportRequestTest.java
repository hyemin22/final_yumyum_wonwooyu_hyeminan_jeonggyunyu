package com.yumyum.backend.recipe.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RecipeImportRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @AfterAll
    static void tearDown() {
        validator = null;
    }

    // recipe.source_url 컬럼이 VARCHAR(2000)이므로, 그 안의 URL은 통과한다.
    @Test
    @DisplayName("source_url이 2000자 이하면 검증 통과")
    void sourceUrl_withinLimit_valid() {
        RecipeImportRequest request = request("a".repeat(2000));

        Set<ConstraintViolation<RecipeImportRequest>> violations = validator.validate(request);

        assertThat(violations).isEmpty();
    }

    // 2000자 초과 URL은 DB INSERT 단계에서 데이터초과 오류가 나기 전에 400으로 걸러져야 한다.
    @Test
    @DisplayName("source_url이 2000자 초과면 검증 실패")
    void sourceUrl_exceedsLimit_invalid() {
        RecipeImportRequest request = request("a".repeat(2001));

        Set<ConstraintViolation<RecipeImportRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(violations)
                .anyMatch(v -> v.getPropertyPath().toString().equals("sourceUrl"));
    }

    private RecipeImportRequest request(String sourceUrl) {
        RecipeImportRequest request = new RecipeImportRequest();
        request.setSource("youtube");
        request.setSourceUrl(sourceUrl);
        return request;
    }
}
