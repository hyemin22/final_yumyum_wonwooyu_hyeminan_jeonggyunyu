package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.recipe.dto.RecipeListItemResponse;
import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recipe.service.SavedRecipeService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SavedRecipeListController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class SavedRecipeListControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean SavedRecipeService savedRecipeService;
    @MockitoBean JwtProvider jwtProvider;

    private static final long USER_ID = 3L;
    private static final String BEARER = "Bearer valid-token";

    // 각 테스트에서 사용할 인증된 사용자 JWT 정보를 구성한다.
    @BeforeEach
    void stubJwt() {
        Claims claims = mock(Claims.class);
        when(jwtProvider.getClaims("valid-token"))
                .thenReturn(claims);
        when(claims.get("type", String.class))
                .thenReturn("access");
        when(claims.getSubject())
                .thenReturn(String.valueOf(USER_ID));
    }

    // 기본 정렬과 페이지 크기로 로그인 사용자의 저장 목록을 조회한다.
    @Test
    @DisplayName("저장 목록 기본 조회 성공 → 200")
    void getSavedRecipes_defaultCondition() throws Exception {
        when(savedRecipeService.getSavedRecipes(
                USER_ID, "recent", null, 24))
                .thenReturn(new RecipeListResponse(
                        List.of(card()), "next-cursor"));

        mockMvc.perform(get("/me/saved")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[0].save_count")
                        .value(10))
                .andExpect(jsonPath("$.items[0].tags[0]")
                        .value("한식"))
                .andExpect(jsonPath("$.next_cursor")
                        .value("next-cursor"));

        verify(savedRecipeService).getSavedRecipes(
                USER_ID, "recent", null, 24);
    }

    // 저장 목록 쿼리 파라미터를 서비스에 그대로 전달한다.
    @Test
    @DisplayName("저장 목록 쿼리 파라미터 전달")
    void getSavedRecipes_parameters() throws Exception {
        when(savedRecipeService.getSavedRecipes(
                USER_ID, "popular", "cursor-value", 36))
                .thenReturn(new RecipeListResponse(
                        List.of(), null));

        mockMvc.perform(get("/me/saved")
                        .header("Authorization", BEARER)
                        .queryParam("sort", "popular")
                        .queryParam("cursor", "cursor-value")
                        .queryParam("limit", "36"))
                .andExpect(status().isOk());

        verify(savedRecipeService).getSavedRecipes(
                USER_ID, "popular", "cursor-value", 36);
    }

    // 인증 없이 저장 목록을 조회하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("저장 목록 인증 없음 → 401")
    void getSavedRecipes_unauthenticated() throws Exception {
        mockMvc.perform(get("/me/saved"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(savedRecipeService);
    }

    // 서비스의 잘못된 조건 예외를 공통 400 오류 응답으로 반환한다.
    @Test
    @DisplayName("잘못된 저장 목록 조건 → 400")
    void getSavedRecipes_invalidCondition() throws Exception {
        when(savedRecipeService.getSavedRecipes(
                USER_ID, "latest", null, 24))
                .thenThrow(new BusinessException(
                        ErrorCode.INVALID_INPUT));

        mockMvc.perform(get("/me/saved")
                        .header("Authorization", BEARER)
                        .queryParam("sort", "latest"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));
    }

    // 저장 목록 응답 검증용 레시피 카드 DTO를 생성한다.
    private RecipeListItemResponse card() {
        RecipeListItem recipe = new RecipeListItem();
        recipe.setId(1L);
        recipe.setTitle("김치볶음밥");
        recipe.setSource("youtube");
        recipe.setSaveCount(10);

        return new RecipeListItemResponse(
                recipe, List.of("한식"));
    }
}
