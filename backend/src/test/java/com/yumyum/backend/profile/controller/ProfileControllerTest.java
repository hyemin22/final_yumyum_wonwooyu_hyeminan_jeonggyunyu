package com.yumyum.backend.profile.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.profile.dto.GoalPreviewResponse;
import com.yumyum.backend.profile.dto.ProfileResponse;
import com.yumyum.backend.profile.service.ProfileService;
import com.yumyum.backend.auth.domain.User;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProfileController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class ProfileControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean ProfileService profileService;
    @MockitoBean JwtProvider jwtProvider;

    private static final long USER_ID = 1L;
    private static final String BEARER = "Bearer valid-token";

    private ProfileResponse sampleProfile() {
        User user = new User();
        user.setId(USER_ID);
        user.setNickname("테스터");
        user.setIsOnboarded(false);
        return new ProfileResponse(user);
    }

    @BeforeEach
    void stubJwt() {
        Claims claims = mock(Claims.class);
        when(jwtProvider.getClaims("valid-token")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("access");
        when(claims.getSubject()).thenReturn(String.valueOf(USER_ID));
    }

    // ─── GET /me ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("내 프로필 조회 성공 → 200")
    void getProfile_성공_200() throws Exception {
        when(profileService.getProfile(USER_ID)).thenReturn(sampleProfile());

        mockMvc.perform(get("/me").header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(USER_ID))
                .andExpect(jsonPath("$.nickname").value("테스터"))
                .andExpect(jsonPath("$.is_onboarded").value(false));
    }

    @Test
    @DisplayName("인증 없이 프로필 조회 → 401")
    void getProfile_인증없음_401() throws Exception {
        mockMvc.perform(get("/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("존재하지 않는 유저 조회 → 404 USER_NOT_FOUND")
    void getProfile_유저없음_404() throws Exception {
        when(profileService.getProfile(USER_ID))
                .thenThrow(new BusinessException(ErrorCode.USER_NOT_FOUND));

        mockMvc.perform(get("/me").header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    // ─── PATCH /me ────────────────────────────────────────────────────────

    @Test
    @DisplayName("프로필 수정 성공 → 200")
    void updateProfile_성공_200() throws Exception {
        User updated = new User();
        updated.setId(USER_ID);
        updated.setNickname("새닉네임");
        updated.setIsOnboarded(false);
        when(profileService.updateProfile(eq(USER_ID), any())).thenReturn(new ProfileResponse(updated));

        mockMvc.perform(patch("/me")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"새닉네임\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("새닉네임"));
    }

    @Test
    @DisplayName("닉네임 50자 초과 → 400 INVALID_INPUT")
    void updateProfile_닉네임초과_400() throws Exception {
        String longNickname = "a".repeat(51);

        mockMvc.perform(patch("/me")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"" + longNickname + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ─── PATCH /me/body ───────────────────────────────────────────────────

    @Test
    @DisplayName("신체 정보 수정 성공 → 200")
    void updateBody_성공_200() throws Exception {
        when(profileService.updateBody(eq(USER_ID), any())).thenReturn(sampleProfile());

        mockMvc.perform(patch("/me/body")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"height_cm\":170,\"weight_kg\":65.0,\"target_weight_kg\":60.0}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("신체 정보 음수값 → 400 INVALID_INPUT")
    void updateBody_음수값_400() throws Exception {
        mockMvc.perform(patch("/me/body")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"height_cm\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ─── POST /me/goal/preview ────────────────────────────────────────────

    @Test
    @DisplayName("목표 미리보기 성공 → 200")
    void previewGoal_성공_200() throws Exception {
        when(profileService.previewGoal(any())).thenReturn(new GoalPreviewResponse(1500, 50, 25, 25));

        mockMvc.perform(post("/me/goal/preview")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"height_cm\":170,\"weight_kg\":70.0,\"target_weight_kg\":65.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.target_kcal").value(1500));
    }

    @Test
    @DisplayName("목표 미리보기 필수 필드 누락 → 400 INVALID_INPUT")
    void previewGoal_필드누락_400() throws Exception {
        mockMvc.perform(post("/me/goal/preview")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"height_cm\":170}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ─── PUT /me/goal ─────────────────────────────────────────────────────

    @Test
    @DisplayName("목표 저장 성공 → 200")
    void updateGoal_성공_200() throws Exception {
        when(profileService.updateGoal(eq(USER_ID), any())).thenReturn(sampleProfile());

        mockMvc.perform(put("/me/goal")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"target_kcal\":2000,\"macro_carb_pct\":50,\"macro_protein_pct\":25,\"macro_fat_pct\":25}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("목표 저장 필수 필드 누락 → 400 INVALID_INPUT")
    void updateGoal_필드누락_400() throws Exception {
        mockMvc.perform(put("/me/goal")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"target_kcal\":2000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    @DisplayName("목표 저장 탄단지 비율 합계 100 초과 → 400 INVALID_INPUT")
    void updateGoal_비율합계오류_400() throws Exception {
        mockMvc.perform(put("/me/goal")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"target_kcal\":2000,\"macro_carb_pct\":100,\"macro_protein_pct\":100,\"macro_fat_pct\":100}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ─── POST /me/onboarding/complete ─────────────────────────────────────

    @Test
    @DisplayName("온보딩 완료 → 204")
    void completeOnboarding_성공_204() throws Exception {
        mockMvc.perform(post("/me/onboarding/complete")
                        .header("Authorization", BEARER))
                .andExpect(status().isNoContent());

        verify(profileService).completeOnboarding(USER_ID);
    }

    // ─── DELETE /me ───────────────────────────────────────────────────────

    @Test
    @DisplayName("회원 탈퇴 성공 → 204")
    void deleteAccount_성공_204() throws Exception {
        mockMvc.perform(delete("/me")
                        .header("Authorization", BEARER))
                .andExpect(status().isNoContent());

        verify(profileService).deleteAccount(USER_ID);
    }

    @Test
    @DisplayName("탈퇴 대상 유저 없음 → 404 USER_NOT_FOUND")
    void deleteAccount_유저없음_404() throws Exception {
        doThrow(new BusinessException(ErrorCode.USER_NOT_FOUND))
                .when(profileService).deleteAccount(USER_ID);

        mockMvc.perform(delete("/me")
                        .header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }
}
