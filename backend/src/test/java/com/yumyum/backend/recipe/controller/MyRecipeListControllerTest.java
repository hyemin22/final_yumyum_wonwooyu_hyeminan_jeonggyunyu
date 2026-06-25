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

    @Test
    @DisplayName("인증된 사용자의 내 영상 목록 조회를 성공한다")
    void getMyRecipes_success() throws Exception {
        when(myRecipeListService.getMyRecipes(USER_ID, "recent", null, null))
                .thenReturn(new MyRecipeListResponse(List.of(), null));

        mockMvc.perform(get("/me/recipes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.next_cursor").isEmpty());

        verify(myRecipeListService).getMyRecipes(USER_ID, "recent", null, null);
    }

    @Test
    @DisplayName("전달된 커서와 리밋을 서비스에 전달한다")
    void getMyRecipes_parameters() throws Exception {
        when(myRecipeListService.getMyRecipes(USER_ID, "recent", "cursor-value", 36))
                .thenReturn(new MyRecipeListResponse(List.of(), "next-cursor"));

        mockMvc.perform(get("/me/recipes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
                        .param("cursor", "cursor-value")
                        .param("limit", "36"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next_cursor").value("next-cursor"));

        verify(myRecipeListService).getMyRecipes(USER_ID, "recent", "cursor-value", 36);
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
        recipe.setStatus("live");
        return new MyRecipeListItemResponse(recipe, List.of());
    }
}
