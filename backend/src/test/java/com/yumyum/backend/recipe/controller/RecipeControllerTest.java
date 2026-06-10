package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.service.RecipeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RecipeController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class RecipeControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean RecipeService recipeService;
    @MockitoBean JwtProvider jwtProvider;

    // 인증 없이도 공개 레시피 목록을 조회한다
    @Test
    @DisplayName("비로그인 레시피 목록 조회 성공 → 200")
    void getRecipes_비로그인_성공() throws Exception {
        when(recipeService.getRecipes(
                isNull(), isNull(), isNull(),
                eq("latest"), isNull(), eq(24)))
                .thenReturn(new RecipeListResponse(List.of(), null));

        mockMvc.perform(get("/recipes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.next_cursor").isEmpty());

        verify(recipeService).getRecipes(
                null, null, null, "latest", null, 24);
    }

    // 필터, 정렬, 커서, 페이지 크기 파라미터를 서비스에 전달한다
    @Test
    @DisplayName("레시피 목록 쿼리 파라미터 전달")
    void getRecipes_파라미터전달() throws Exception {
        when(recipeService.getRecipes(
                anyList(), anyList(), eq(30),
                eq("popular"), eq("cursor-value"), eq(36)))
                .thenReturn(new RecipeListResponse(List.of(), null));

        mockMvc.perform(get("/recipes")
                        .queryParam("tags", "한식,고단백")
                        .queryParam("difficulties", "easy", "medium")
                        .queryParam("max_minutes", "30")
                        .queryParam("sort", "popular")
                        .queryParam("cursor", "cursor-value")
                        .queryParam("limit", "36"))
                .andExpect(status().isOk());

        verify(recipeService).getRecipes(
                List.of("한식", "고단백"),
                List.of("easy", "medium"),
                30,
                "popular",
                "cursor-value",
                36);
    }

    // 서비스의 잘못된 입력 예외를 공통 오류 응답으로 반환한다
    @Test
    @DisplayName("잘못된 목록 조건 → 400 INVALID_INPUT")
    void getRecipes_잘못된조건_400() throws Exception {
        when(recipeService.getRecipes(
                isNull(), isNull(), isNull(),
                eq("wrong"), isNull(), eq(24)))
                .thenThrow(new BusinessException(ErrorCode.INVALID_INPUT));

        mockMvc.perform(get("/recipes")
                        .queryParam("sort", "wrong"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));
    }

    // 숫자 파라미터의 타입이 잘못되면 공통 잘못된 요청 응답을 반환한다
    @Test
    @DisplayName("페이지 크기 타입 오류 → 400 INVALID_INPUT")
    void getRecipes_limit타입오류_400() throws Exception {
        mockMvc.perform(get("/recipes")
                        .queryParam("limit", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));
    }
}
