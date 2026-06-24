package com.yumyum.backend.meal.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.meal.dto.FoodResponse;
import com.yumyum.backend.meal.dto.FoodSearchResponse;
import com.yumyum.backend.meal.domain.Food;
import com.yumyum.backend.meal.service.FoodService;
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

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FoodController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class FoodControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean FoodService foodService;
    @MockitoBean JwtProvider jwtProvider;

    private static final long USER_ID = 1L;
    private static final String BEARER = "Bearer valid-token";

    @BeforeEach
    void stubJwt() {
        Claims claims = mock(Claims.class);
        when(jwtProvider.getClaims("valid-token")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("access");
        when(claims.getSubject()).thenReturn(String.valueOf(USER_ID));
    }

    @Test
    @DisplayName("음식 검색 성공 → 200")
    void search_성공_200() throws Exception {
        Food food = new Food();
        food.setId(5L);
        food.setName("닭가슴살");
        when(foodService.search("닭", null, 20)).thenReturn(new FoodSearchResponse(List.of(new FoodResponse(food)), null));

        mockMvc.perform(get("/foods/search").param("q", "닭").header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("닭가슴살"))
                .andExpect(jsonPath("$.next_cursor").isEmpty());
    }

    @Test
    @DisplayName("다음 페이지 있음 → next_cursor가 문자열로 직렬화된다")
    void search_nextCursor_문자열_직렬화() throws Exception {
        Food food = new Food();
        food.setId(5L);
        food.setName("닭가슴살");
        food.setMaker("하림");
        when(foodService.search("닭", null, 20)).thenReturn(new FoodSearchResponse(List.of(new FoodResponse(food)), "5"));

        mockMvc.perform(get("/foods/search").param("q", "닭").header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("닭가슴살"))
                .andExpect(jsonPath("$.items[0].brand").value("하림"))
                .andExpect(jsonPath("$.next_cursor").value("5"));
    }

    @Test
    @DisplayName("limit이 100 초과 → 400 INVALID_INPUT")
    void search_limit초과_400() throws Exception {
        mockMvc.perform(get("/foods/search").param("q", "닭").param("limit", "101").header("Authorization", BEARER))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        verify(foodService, never()).search(any(), any(), anyInt());
    }

    @Test
    @DisplayName("limit이 1 미만 → 400 INVALID_INPUT")
    void search_limit0이하_400() throws Exception {
        mockMvc.perform(get("/foods/search").param("q", "닭").param("limit", "0").header("Authorization", BEARER))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        verify(foodService, never()).search(any(), any(), anyInt());
    }
}
