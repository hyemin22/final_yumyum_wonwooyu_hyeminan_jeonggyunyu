package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.recipe.dto.RecipeSaveResponse;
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

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SavedRecipeController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class SavedRecipeControllerTest {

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

    // 인증 사용자의 저장 요청 결과를 snake_case 응답으로 반환한다.
    @Test
    @DisplayName("레시피 저장 성공 → 200")
    void saveRecipe_success() throws Exception {
        when(savedRecipeService.saveRecipe(USER_ID, 1L))
                .thenReturn(new RecipeSaveResponse(true, 11));

        mockMvc.perform(post("/recipes/1/save")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.is_saved").value(true))
                .andExpect(jsonPath("$.save_count").value(11));

        verify(savedRecipeService).saveRecipe(USER_ID, 1L);
    }

    // 인증 사용자의 저장 취소 결과를 snake_case 응답으로 반환한다.
    @Test
    @DisplayName("레시피 저장 취소 성공 → 200")
    void cancelRecipeSave_success() throws Exception {
        when(savedRecipeService.cancelRecipeSave(USER_ID, 1L))
                .thenReturn(new RecipeSaveResponse(false, 10));

        mockMvc.perform(delete("/recipes/1/save")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.is_saved").value(false))
                .andExpect(jsonPath("$.save_count").value(10));

        verify(savedRecipeService)
                .cancelRecipeSave(USER_ID, 1L);
    }

    // 인증 없이 저장 API를 호출하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("레시피 저장 인증 없음 → 401")
    void saveRecipe_unauthenticated() throws Exception {
        mockMvc.perform(post("/recipes/1/save"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(savedRecipeService);
    }

    // 인증 없이 저장 취소 API를 호출하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("레시피 저장 취소 인증 없음 → 401")
    void cancelRecipeSave_unauthenticated() throws Exception {
        mockMvc.perform(delete("/recipes/1/save"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(savedRecipeService);
    }

    // 저장 대상이 공개 레시피가 아니면 공통 404 오류를 반환한다.
    @Test
    @DisplayName("저장 대상 레시피 없음 → 404")
    void saveRecipe_recipeNotFound() throws Exception {
        when(savedRecipeService.saveRecipe(USER_ID, 1L))
                .thenThrow(new BusinessException(
                        ErrorCode.RECIPE_NOT_FOUND));

        mockMvc.perform(post("/recipes/1/save")
                        .header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("RECIPE_NOT_FOUND"));
    }
}
