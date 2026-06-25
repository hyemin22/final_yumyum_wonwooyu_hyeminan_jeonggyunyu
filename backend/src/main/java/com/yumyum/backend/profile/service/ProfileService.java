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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.ZoneId;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ProfileService {

    private static final ZoneId SEOUL_ZONE =
            ZoneId.of("Asia/Seoul");

    private final UserMapper userMapper;
    private final RefreshTokenMapper refreshTokenMapper;
    private final PhotoStorage photoStorage;
    private final PhotoValidator photoValidator;
    private final SummaryAggregationService summaryAggregationService;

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
        User user = findActiveUser(userId);
        boolean hadCompleteGoal = hasCompleteGoal(user);

        User patch = new User();
        patch.setId(userId);
        patch.setTargetKcal(req.getTargetKcal());
        patch.setMacroCarbPct(req.getMacroCarbPct());
        patch.setMacroProteinPct(req.getMacroProteinPct());
        patch.setMacroFatPct(req.getMacroFatPct());
        userMapper.updateGoal(patch);

        if (hadCompleteGoal) {
            summaryAggregationService.recalculateForDate(
                    userId,
                    LocalDate.now(SEOUL_ZONE));
        } else {
            summaryAggregationService.recalculateForUser(userId);
        }
        return getProfile(userId);
    }

    @Transactional(readOnly = true)
    public GoalPreviewResponse previewGoal(GoalPreviewRequest req) {
        int targetKcal = calculateTargetKcal(req.getWeightKg(), req.getTargetWeightKg(), req.getHeightCm());
        return new GoalPreviewResponse(targetKcal, 50, 25, 25);
    }

    public AvatarResponse uploadAvatar(Long userId, MultipartFile photo) {
        String format = photoValidator.validate(photo);
        User user = findActiveUser(userId);
        String oldAvatarKey = user.getAvatarUrl();
        String newKey = photoStorage.store(photo, "avatars/" + userId, format);
        user.setAvatarUrl(newKey);
        try {
            userMapper.updateProfile(user);
        } catch (RuntimeException e) {
            // DB 저장 실패 시 이미 업로드된 S3 객체가 고아로 남지 않도록 정리
            photoStorage.delete(newKey);
            throw e;
        }

        boolean hasOldAvatar = oldAvatarKey != null && oldAvatarKey.startsWith("avatars/");
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != TransactionSynchronization.STATUS_COMMITTED) {
                        // 트랜잭션 롤백 시 새로 업로드한 사진 정리
                        deletePhotoQuietly(newKey);
                    } else if (hasOldAvatar) {
                        // 커밋 후 교체된 기존 사진 정리
                        deletePhotoQuietly(oldAvatarKey);
                    }
                }
            });
        } else if (hasOldAvatar) {
            deletePhotoQuietly(oldAvatarKey);
        }

        return new AvatarResponse(photoStorage.toUrl(newKey));
    }

    // 트랜잭션 완료 후 S3 정리 단계이므로, 삭제 실패가 API 응답을 500으로 만들지 않도록 로그만 남김
    private void deletePhotoQuietly(String photoKey) {
        try {
            photoStorage.delete(photoKey);
        } catch (RuntimeException e) {
            log.error("아바타 교체 후 S3 사진 삭제 실패 (정리 필요): photoKey={}", photoKey, e);
        }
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
    // Checks whether the user already has every value needed to calculate balance scores.
    private boolean hasCompleteGoal(User user) {
        return user.getTargetKcal() != null
                && user.getMacroCarbPct() != null
                && user.getMacroProteinPct() != null
                && user.getMacroFatPct() != null;
    }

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
        double weightDiffKg = weightKg - targetWeightKg;
        double adjustKcal = Math.max(-350, Math.min(350, weightDiffKg * 90));
        return (int) Math.max(1200, tdee - adjustKcal);
    }
}
