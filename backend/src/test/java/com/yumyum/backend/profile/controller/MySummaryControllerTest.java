package com.yumyum.backend.profile.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.profile.dto.MySummaryResponse;
import com.yumyum.backend.profile.service.MySummaryService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MySummaryController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class MySummaryControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean MySummaryService mySummaryService;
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

    // 로그인 사용자의 마이페이지 집계(사진·영상·저장·스토리)를 한 번에 반환한다.
    @Test
    @DisplayName("마이 요약 조회 성공 → 200")
    void getSummary_success() throws Exception {
        when(mySummaryService.getSummary(USER_ID))
                .thenReturn(new MySummaryResponse(5L, 3L, 8L, 2L, 12));

        mockMvc.perform(get("/me/summary")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.photo_count").value(5))
                .andExpect(jsonPath("$.video_count").value(3))
                .andExpect(jsonPath("$.saved_count").value(8))
                .andExpect(jsonPath("$.story_count").value(2))
                .andExpect(jsonPath("$.streak_days").value(12));

        verify(mySummaryService).getSummary(USER_ID);
    }

    // 인증 없이 조회하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("마이 요약 인증 없음 → 401")
    void getSummary_unauthenticated() throws Exception {
        mockMvc.perform(get("/me/summary"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(mySummaryService);
    }
}
