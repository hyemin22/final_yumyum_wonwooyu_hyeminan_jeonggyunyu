package com.yumyum.backend.meal.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.dto.MealPhotoListResponse;
import com.yumyum.backend.meal.dto.MealPhotoResponse;
import com.yumyum.backend.meal.service.MyPhotoService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MyPhotoController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class MyPhotoControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean MyPhotoService myPhotoService;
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

    // 로그인 사용자의 내 사진 목록을 presigned URL·다음 커서와 함께 반환한다.
    @Test
    @DisplayName("내 사진 목록 기본 조회 성공 → 200")
    void getMyPhotos_success() throws Exception {
        when(myPhotoService.getMyPhotos(USER_ID, null, null))
                .thenReturn(new MealPhotoListResponse(
                        List.of(photo()), "next-cursor"));

        mockMvc.perform(get("/me/photos")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[0].photo_url")
                        .value("https://s3/presigned/m1"))
                .andExpect(jsonPath("$.items[0].kcal").value(400))
                .andExpect(jsonPath("$.next_cursor").value("next-cursor"));

        verify(myPhotoService).getMyPhotos(USER_ID, null, null);
    }

    // 쿼리 파라미터(cursor·limit)를 서비스에 그대로 전달한다.
    @Test
    @DisplayName("내 사진 목록 쿼리 파라미터 전달")
    void getMyPhotos_parameters() throws Exception {
        when(myPhotoService.getMyPhotos(USER_ID, "cursor-value", 36))
                .thenReturn(new MealPhotoListResponse(List.of(), null));

        mockMvc.perform(get("/me/photos")
                        .header("Authorization", BEARER)
                        .queryParam("cursor", "cursor-value")
                        .queryParam("limit", "36"))
                .andExpect(status().isOk());

        verify(myPhotoService).getMyPhotos(USER_ID, "cursor-value", 36);
    }

    // 인증 없이 조회하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("내 사진 목록 인증 없음 → 401")
    void getMyPhotos_unauthenticated() throws Exception {
        mockMvc.perform(get("/me/photos"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(myPhotoService);
    }

    private MealPhotoResponse photo() {
        MealEntry entry = new MealEntry();
        entry.setId(1L);
        entry.setSlot("lunch");
        entry.setEatenAt(LocalDateTime.of(2026, 6, 14, 12, 0));
        entry.setStatus("done");
        entry.setKcal(400);
        return new MealPhotoResponse(entry, "https://s3/presigned/m1");
    }
}
