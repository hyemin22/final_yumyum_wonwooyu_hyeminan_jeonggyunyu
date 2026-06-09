package com.yumyum.backend.profile.service;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.mapper.RefreshTokenMapper;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.profile.dto.AvatarResponse;
import com.yumyum.backend.profile.dto.GoalPreviewRequest;
import com.yumyum.backend.profile.dto.GoalPreviewResponse;
import com.yumyum.backend.profile.dto.GoalRequest;
import com.yumyum.backend.profile.dto.ProfileResponse;
import com.yumyum.backend.profile.dto.UpdateBodyRequest;
import com.yumyum.backend.profile.dto.UpdateProfileRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class ProfileService {

    private final UserMapper userMapper;
    private final RefreshTokenMapper refreshTokenMapper;
    private final PhotoStorage photoStorage;

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long userId) {
        User user = findActiveUser(userId);
        resolveAvatarUrl(user);
        return new ProfileResponse(user);
    }

    public ProfileResponse updateProfile(Long userId, UpdateProfileRequest req) {
        User user = findActiveUser(userId);
        if (req.getNickname() != null) user.setNickname(req.getNickname());
        if (req.getAvatarUrl() != null) user.setAvatarUrl(req.getAvatarUrl());
        userMapper.updateProfile(user);
        return getProfile(userId);
    }

    public ProfileResponse updateBody(Long userId, UpdateBodyRequest req) {
        User user = findActiveUser(userId);
        if (req.getHeightCm() != null) user.setHeightCm(req.getHeightCm());
        if (req.getWeightKg() != null) user.setWeightKg(req.getWeightKg());
        if (req.getTargetWeightKg() != null) user.setTargetWeightKg(req.getTargetWeightKg());
        userMapper.updateBody(user);
        return getProfile(userId);
    }

    public ProfileResponse updateGoal(Long userId, GoalRequest req) {
        findActiveUser(userId);
        User patch = new User();
        patch.setId(userId);
        patch.setTargetKcal(req.getTargetKcal());
        patch.setMacroCarbPct(req.getMacroCarbPct());
        patch.setMacroProteinPct(req.getMacroProteinPct());
        patch.setMacroFatPct(req.getMacroFatPct());
        userMapper.updateGoal(patch);
        return getProfile(userId);
    }

    @Transactional(readOnly = true)
    public GoalPreviewResponse previewGoal(GoalPreviewRequest req) {
        int targetKcal = calculateTargetKcal(req.getWeightKg(), req.getTargetWeightKg(), req.getHeightCm());
        return new GoalPreviewResponse(targetKcal, 50, 25, 25);
    }

    public AvatarResponse uploadAvatar(Long userId, MultipartFile photo) {
        User user = findActiveUser(userId);
        String key = photoStorage.store(photo, "avatars/" + userId);
        user.setAvatarUrl(key);
        userMapper.updateProfile(user);
        return new AvatarResponse(photoStorage.toUrl(key));
    }

    public void completeOnboarding(Long userId) {
        findActiveUser(userId);
        userMapper.completeOnboarding(userId);
    }

    public void deleteAccount(Long userId) {
        findActiveUser(userId);
        userMapper.softDelete(userId);
        // 탈퇴 즉시 세션 종료 — refresh token을 남겨두면 만료 전까지 갱신 시도가 가능해짐
        refreshTokenMapper.deleteByUserId(userId);
    }

    private User findActiveUser(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        return user;
    }

    // S3 key(avatars/…)를 pre-signed URL로 변환. 외부 URL이나 null이면 그대로 유지
    private void resolveAvatarUrl(User user) {
        String avatarUrl = user.getAvatarUrl();
        if (avatarUrl != null && avatarUrl.startsWith("avatars/")) {
            user.setAvatarUrl(photoStorage.toUrl(avatarUrl));
        }
    }

    // Mifflin-St Jeor (gender-neutral avg) × 1.375 (light activity), deficit/surplus ±500
    private int calculateTargetKcal(float weightKg, float targetWeightKg, int heightCm) {
        double bmr = 10 * weightKg + 6.25 * heightCm - 100;
        double tdee = bmr * 1.375;
        if (targetWeightKg < weightKg) return (int) Math.max(1200, tdee - 500);
        if (targetWeightKg > weightKg) return (int) (tdee + 300);
        return (int) tdee;
    }
}
