package com.yumyum.backend.profile.service;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.mapper.RefreshTokenMapper;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.profile.dto.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock UserMapper userMapper;
    @Mock RefreshTokenMapper refreshTokenMapper;
    @InjectMocks ProfileService profileService;

    private User activeUser(long id) {
        User user = new User();
        user.setId(id);
        user.setNickname("테스터");
        user.setIsOnboarded(false);
        return user;
    }

    // ─── getProfile ───────────────────────────────────────────────────────

    @Test
    @DisplayName("프로필 조회 성공")
    void getProfile_성공() {
        when(userMapper.findById(1L)).thenReturn(activeUser(1L));

        ProfileResponse res = profileService.getProfile(1L);

        assertThat(res.getNickname()).isEqualTo("테스터");
        assertThat(res.getIsOnboarded()).isFalse();
    }

    @Test
    @DisplayName("존재하지 않는 유저 조회 → USER_NOT_FOUND")
    void getProfile_유저없음_예외() {
        when(userMapper.findById(99L)).thenReturn(null);

        assertThatThrownBy(() -> profileService.getProfile(99L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    // ─── updateProfile ────────────────────────────────────────────────────

    @Test
    @DisplayName("닉네임·아바타 수정 성공")
    void updateProfile_성공() {
        User user = activeUser(1L);
        when(userMapper.findById(1L)).thenReturn(user).thenReturn(user);

        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setNickname("변경닉네임");

        ProfileResponse res = profileService.updateProfile(1L, req);

        verify(userMapper).updateProfile(any());
        assertThat(res.getNickname()).isEqualTo("변경닉네임");
    }

    // ─── updateBody ───────────────────────────────────────────────────────

    @Test
    @DisplayName("신체 정보 수정 성공")
    void updateBody_성공() {
        User user = activeUser(1L);
        when(userMapper.findById(1L)).thenReturn(user).thenReturn(user);

        UpdateBodyRequest req = new UpdateBodyRequest();
        req.setHeightCm(170);
        req.setWeightKg(65.0f);

        profileService.updateBody(1L, req);

        verify(userMapper).updateBody(any());
    }

    // ─── updateGoal ───────────────────────────────────────────────────────

    @Test
    @DisplayName("목표 수정 성공")
    void updateGoal_성공() {
        User user = activeUser(1L);
        when(userMapper.findById(1L)).thenReturn(user).thenReturn(user);

        GoalRequest req = new GoalRequest();
        req.setTargetKcal(2000);
        req.setMacroCarbPct(50);
        req.setMacroProteinPct(25);
        req.setMacroFatPct(25);

        profileService.updateGoal(1L, req);

        verify(userMapper).updateGoal(any());
    }

    // ─── previewGoal ──────────────────────────────────────────────────────

    @Test
    @DisplayName("목표 미리보기 — 감량 시 적자 칼로리 반환")
    void previewGoal_감량() {
        GoalPreviewRequest req = new GoalPreviewRequest();
        req.setHeightCm(170);
        req.setWeightKg(70.0f);
        req.setTargetWeightKg(65.0f);

        GoalPreviewResponse res = profileService.previewGoal(req);

        assertThat(res.getTargetKcal()).isGreaterThanOrEqualTo(1200);
        assertThat(res.getMacroCarbPct() + res.getMacroProteinPct() + res.getMacroFatPct()).isEqualTo(100);
    }

    @Test
    @DisplayName("목표 미리보기 — 증량 시 잉여 칼로리 반환")
    void previewGoal_증량() {
        GoalPreviewRequest req = new GoalPreviewRequest();
        req.setHeightCm(170);
        req.setWeightKg(60.0f);
        req.setTargetWeightKg(65.0f);

        GoalPreviewResponse res = profileService.previewGoal(req);

        assertThat(res.getTargetKcal()).isGreaterThan(0);
    }

    @Test
    @DisplayName("목표 미리보기 — 유지 시 TDEE 반환")
    void previewGoal_유지() {
        GoalPreviewRequest req = new GoalPreviewRequest();
        req.setHeightCm(170);
        req.setWeightKg(65.0f);
        req.setTargetWeightKg(65.0f);

        GoalPreviewResponse res = profileService.previewGoal(req);

        assertThat(res.getTargetKcal()).isGreaterThan(0);
    }

    // ─── completeOnboarding ───────────────────────────────────────────────

    @Test
    @DisplayName("온보딩 완료 처리 성공")
    void completeOnboarding_성공() {
        when(userMapper.findById(1L)).thenReturn(activeUser(1L));

        profileService.completeOnboarding(1L);

        verify(userMapper).completeOnboarding(1L);
    }

    // ─── deleteAccount ────────────────────────────────────────────────────

    @Test
    @DisplayName("회원 탈퇴 — softDelete 및 refresh token 일괄 삭제 확인")
    void deleteAccount_성공() {
        when(userMapper.findById(1L)).thenReturn(activeUser(1L));

        profileService.deleteAccount(1L);

        verify(userMapper).softDelete(1L);
        verify(refreshTokenMapper).deleteByUserId(1L);
    }

    @Test
    @DisplayName("이미 탈퇴한 유저 삭제 시도 → USER_NOT_FOUND")
    void deleteAccount_유저없음_예외() {
        when(userMapper.findById(99L)).thenReturn(null);

        assertThatThrownBy(() -> profileService.deleteAccount(99L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.USER_NOT_FOUND);
    }
}
