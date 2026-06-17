package com.yumyum.backend.profile.service;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.mapper.RefreshTokenMapper;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.common.storage.PhotoValidator;
import com.yumyum.backend.profile.dto.AvatarResponse;
import com.yumyum.backend.profile.dto.GoalPreviewRequest;
import com.yumyum.backend.profile.dto.GoalPreviewResponse;
import com.yumyum.backend.profile.dto.GoalRequest;
import com.yumyum.backend.profile.dto.ProfileResponse;
import com.yumyum.backend.profile.dto.UpdateBodyRequest;
import com.yumyum.backend.profile.dto.UpdateProfileRequest;
import com.yumyum.backend.statistics.service.SummaryAggregationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    UserMapper userMapper;

    @Mock
    RefreshTokenMapper refreshTokenMapper;

    @Mock
    PhotoStorage photoStorage;

    @Mock
    PhotoValidator photoValidator;

    @Mock
    SummaryAggregationService summaryAggregationService;

    @InjectMocks
    ProfileService profileService;

    // Builds an active user used by profile service tests.
    private User activeUser(long id) {
        User user = new User();
        user.setId(id);
        user.setNickname("test-user");
        user.setIsOnboarded(false);
        return user;
    }

    @Test
    @DisplayName("Get profile returns active user")
    void getProfile_success() {
        when(userMapper.findById(1L)).thenReturn(activeUser(1L));

        ProfileResponse result = profileService.getProfile(1L);

        assertThat(result.getNickname()).isEqualTo("test-user");
        assertThat(result.getIsOnboarded()).isFalse();
    }

    @Test
    @DisplayName("Get missing profile throws USER_NOT_FOUND")
    void getProfile_missingUser_throwsUserNotFound() {
        when(userMapper.findById(99L)).thenReturn(null);

        assertThatThrownBy(() -> profileService.getProfile(99L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    @Test
    @DisplayName("Update profile saves changed fields")
    void updateProfile_success() {
        User user = activeUser(1L);
        when(userMapper.findById(1L)).thenReturn(user).thenReturn(user);

        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setNickname("changed-user");

        ProfileResponse result =
                profileService.updateProfile(1L, request);

        verify(userMapper).updateProfile(any());
        assertThat(result.getNickname()).isEqualTo("changed-user");
    }

    @Test
    @DisplayName("Update body saves body fields")
    void updateBody_success() {
        User user = activeUser(1L);
        when(userMapper.findById(1L)).thenReturn(user).thenReturn(user);

        UpdateBodyRequest request = new UpdateBodyRequest();
        request.setHeightCm(170);
        request.setWeightKg(65.0f);

        profileService.updateBody(1L, request);

        verify(userMapper).updateBody(any());
    }

    @Test
    @DisplayName("First goal setup recalculates all completed meal dates")
    void updateGoal_firstGoal_recalculatesAllDates() {
        User user = activeUser(1L);
        when(userMapper.findById(1L)).thenReturn(user).thenReturn(user);

        GoalRequest request = goalRequest();

        profileService.updateGoal(1L, request);

        verify(userMapper).updateGoal(any());
        verify(summaryAggregationService).recalculateForUser(1L);
        verify(summaryAggregationService, never())
                .recalculateForDate(eq(1L), any(LocalDate.class));
    }

    @Test
    @DisplayName("Existing goal update recalculates only today")
    void updateGoal_existingGoal_recalculatesTodayOnly() {
        User user = activeUser(1L);
        user.setTargetKcal(1800);
        user.setMacroCarbPct(45);
        user.setMacroProteinPct(30);
        user.setMacroFatPct(25);
        when(userMapper.findById(1L)).thenReturn(user).thenReturn(user);

        GoalRequest request = goalRequest();

        profileService.updateGoal(1L, request);

        verify(userMapper).updateGoal(any());
        verify(summaryAggregationService).recalculateForDate(
                eq(1L),
                any(LocalDate.class));
        verify(summaryAggregationService, never()).recalculateForUser(any());
    }

    @Test
    @DisplayName("Upload first avatar stores new photo")
    void uploadAvatar_withoutExistingAvatar() {
        User user = activeUser(1L);
        when(userMapper.findById(1L)).thenReturn(user);
        MultipartFile photo = mock(MultipartFile.class);
        when(photoValidator.validate(photo)).thenReturn("JPEG");
        when(photoStorage.store(eq(photo), eq("avatars/1"), eq("JPEG")))
                .thenReturn("avatars/1/new.jpg");
        when(photoStorage.toUrl("avatars/1/new.jpg"))
                .thenReturn("https://s3.example.com/avatars/1/new.jpg");

        AvatarResponse result = profileService.uploadAvatar(1L, photo);

        assertThat(result.getUrl())
                .isEqualTo("https://s3.example.com/avatars/1/new.jpg");
        verify(userMapper).updateProfile(user);
        verify(photoStorage, never()).delete(any());
    }

    @Test
    @DisplayName("Upload avatar deletes old S3 avatar after replacement")
    void uploadAvatar_replacesExistingAvatar() {
        User user = activeUser(1L);
        user.setAvatarUrl("avatars/1/old.jpg");
        when(userMapper.findById(1L)).thenReturn(user);
        MultipartFile photo = mock(MultipartFile.class);
        when(photoValidator.validate(photo)).thenReturn("JPEG");
        when(photoStorage.store(eq(photo), eq("avatars/1"), eq("JPEG")))
                .thenReturn("avatars/1/new.jpg");
        when(photoStorage.toUrl("avatars/1/new.jpg"))
                .thenReturn("https://s3.example.com/avatars/1/new.jpg");

        profileService.uploadAvatar(1L, photo);

        verify(photoStorage).delete("avatars/1/old.jpg");
    }

    @Test
    @DisplayName("Upload avatar deletes new photo when DB update fails")
    void uploadAvatar_updateFails_deletesNewPhoto() {
        User user = activeUser(1L);
        when(userMapper.findById(1L)).thenReturn(user);
        MultipartFile photo = mock(MultipartFile.class);
        when(photoValidator.validate(photo)).thenReturn("JPEG");
        when(photoStorage.store(eq(photo), eq("avatars/1"), eq("JPEG")))
                .thenReturn("avatars/1/new.jpg");
        doThrow(new RuntimeException("DB error"))
                .when(userMapper).updateProfile(user);

        assertThatThrownBy(() -> profileService.uploadAvatar(1L, photo))
                .isInstanceOf(RuntimeException.class);

        verify(photoStorage).delete("avatars/1/new.jpg");
    }

    @Test
    @DisplayName("Preview goal returns deficit kcal for weight loss")
    void previewGoal_weightLoss() {
        GoalPreviewRequest request = new GoalPreviewRequest();
        request.setHeightCm(170);
        request.setWeightKg(70.0f);
        request.setTargetWeightKg(65.0f);

        GoalPreviewResponse result = profileService.previewGoal(request);

        assertThat(result.getTargetKcal()).isGreaterThanOrEqualTo(1200);
        assertThat(result.getMacroCarbPct()
                + result.getMacroProteinPct()
                + result.getMacroFatPct()).isEqualTo(100);
    }

    @Test
    @DisplayName("Preview goal returns surplus kcal for weight gain")
    void previewGoal_weightGain() {
        GoalPreviewRequest request = new GoalPreviewRequest();
        request.setHeightCm(170);
        request.setWeightKg(60.0f);
        request.setTargetWeightKg(65.0f);

        GoalPreviewResponse result = profileService.previewGoal(request);

        assertThat(result.getTargetKcal()).isGreaterThan(0);
    }

    @Test
    @DisplayName("Preview goal returns TDEE for weight maintenance")
    void previewGoal_maintainWeight() {
        GoalPreviewRequest request = new GoalPreviewRequest();
        request.setHeightCm(170);
        request.setWeightKg(65.0f);
        request.setTargetWeightKg(65.0f);

        GoalPreviewResponse result = profileService.previewGoal(request);

        assertThat(result.getTargetKcal()).isGreaterThan(0);
    }

    @Test
    @DisplayName("Complete onboarding updates onboarding flag")
    void completeOnboarding_success() {
        when(userMapper.findById(1L)).thenReturn(activeUser(1L));

        profileService.completeOnboarding(1L);

        verify(userMapper).completeOnboarding(1L);
    }

    @Test
    @DisplayName("Delete account soft deletes user and removes refresh tokens")
    void deleteAccount_success() {
        when(userMapper.findById(1L)).thenReturn(activeUser(1L));

        profileService.deleteAccount(1L);

        verify(userMapper).softDelete(1L);
        verify(refreshTokenMapper).deleteByUserId(1L);
    }

    @Test
    @DisplayName("Delete missing account throws USER_NOT_FOUND")
    void deleteAccount_missingUser_throwsUserNotFound() {
        when(userMapper.findById(99L)).thenReturn(null);

        assertThatThrownBy(() -> profileService.deleteAccount(99L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    // Builds a complete goal request used by goal update tests.
    private GoalRequest goalRequest() {
        GoalRequest request = new GoalRequest();
        request.setTargetKcal(2000);
        request.setMacroCarbPct(50);
        request.setMacroProteinPct(25);
        request.setMacroFatPct(25);
        return request;
    }
}
