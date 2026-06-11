package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.recipe.dto.TagListResponse;
import com.yumyum.backend.recipe.service.TagService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TagController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class TagControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean TagService tagService;
    @MockitoBean JwtProvider jwtProvider;

    // 인증 없이 기본 8개의 인기 태그를 조회한다
    @Test
    @DisplayName("비로그인 인기 태그 기본 조회 성공 → 200")
    void getTags_비로그인_성공() throws Exception {
        when(tagService.getPopularTags(8))
                .thenReturn(new TagListResponse(List.of()));

        mockMvc.perform(get("/tags"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());

        verify(tagService).getPopularTags(8);
    }

    // 요청한 인기 태그 개수를 서비스에 전달한다
    @Test
    @DisplayName("인기 태그 limit 전달")
    void getTags_limit전달() throws Exception {
        when(tagService.getPopularTags(15))
                .thenReturn(new TagListResponse(List.of()));

        mockMvc.perform(get("/tags")
                        .queryParam("limit", "15"))
                .andExpect(status().isOk());

        verify(tagService).getPopularTags(15);
    }

    // 서비스의 limit 검증 실패를 공통 오류 응답으로 반환한다
    @Test
    @DisplayName("인기 태그 limit 초과 → 400 INVALID_INPUT")
    void getTags_limit초과_400() throws Exception {
        when(tagService.getPopularTags(16))
                .thenThrow(new BusinessException(ErrorCode.INVALID_INPUT));

        mockMvc.perform(get("/tags")
                        .queryParam("limit", "16"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));
    }

    // 숫자 파라미터의 타입이 잘못되면 공통 오류 응답을 반환한다
    @Test
    @DisplayName("인기 태그 limit 타입 오류 → 400 INVALID_INPUT")
    void getTags_limit타입오류_400() throws Exception {
        mockMvc.perform(get("/tags")
                        .queryParam("limit", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));
    }
}
