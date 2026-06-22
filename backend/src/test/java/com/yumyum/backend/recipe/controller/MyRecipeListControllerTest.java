package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.recipe.dto.MyRecipeListItemResponse;
import com.yumyum.backend.recipe.dto.MyRecipeListResponse;
import com.yumyum.backend.recipe.query.MyRecipeListItem;
import com.yumyum.backend.recipe.service.MyRecipeListService;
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

@WebMvcTest(MyRecipeListController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class MyRecipeListControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean MyRecipeListService myRecipeListService;
    @MockitoBean JwtProvider jwtProvider;

    private static final long USER_ID = 3L;
    private static final String BEARER = "Bearer valid-token";

    @BeforeEach
    void stubJwt() {
        Claims claims = mock(Claims.class);
        when(jwtProvider.getClaims("valid-token")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("access");
        when(claims.getSubject()).thenReturn(String.valueOf(USER_ID));
    }

    // 로그인 사용자의 내 영상 목록을 status·다음 커서와 함께 반환한다.
    @Test
    @DisplayName("내 영상 목록 기본 조회 성공 → 200")
    void getMyRecipes_success() throws Exception {
        when(myRecipeListService.getMyRecipes(USER_ID, null, null))
                .thenReturn(new MyRecipeListResponse(
                        List.of(card()), "next-cursor"));

        mockMvc.perform(get("/me/recipes")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[0].status").value("review"))
                .andExpect(jsonPath("$.items[0].save_count").value(0))
                .andExpect(jsonPath("$.next_cursor").value("next-cursor"));

        verify(myRecipeListService).getMyRecipes(USER_ID, null, null);
    }

    // 쿼리 파라미터(cursor·limit)를 서비스에 그대로 전달한다.
    @Test
    @DisplayName("내 영상 목록 쿼리 파라미터 전달")
    void getMyRecipes_parameters() throws Exception {
        when(myRecipeListService.getMyRecipes(USER_ID, "cursor-value", 36))
                .thenReturn(new MyRecipeListResponse(List.of(), null));

        mockMvc.perform(get("/me/recipes")
                        .header("Authorization", BEARER)
                        .queryParam("cursor", "cursor-value")
                        .queryParam("limit", "36"))
                .andExpect(status().isOk());

        verify(myRecipeListService).getMyRecipes(USER_ID, "cursor-value", 36);
    }

    // 인증 없이 조회하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("내 영상 목록 인증 없음 → 401")
    void getMyRecipes_unauthenticated() throws Exception {
        mockMvc.perform(get("/me/recipes"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(myRecipeListService);
    }

    private MyRecipeListItemResponse card() {
        MyRecipeListItem recipe = new MyRecipeListItem();
        recipe.setId(1L);
        recipe.setTitle("내 영상");
        recipe.setSource("youtube");
        recipe.setSaveCount(0);
        recipe.setStatus("review");
        return new MyRecipeListItemResponse(recipe, List.of());
    }
}
