package com.yumyum.backend.profile.controller;

import com.yumyum.backend.profile.dto.*;
import com.yumyum.backend.profile.service.ProfileService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/me")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public ResponseEntity<ProfileResponse> getProfile(@AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(profileService.getProfile(userId));
    }

    @PatchMapping
    public ResponseEntity<ProfileResponse> updateProfile(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(profileService.updateProfile(userId, request));
    }

    @PatchMapping("/body")
    public ResponseEntity<ProfileResponse> updateBody(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody UpdateBodyRequest request) {
        return ResponseEntity.ok(profileService.updateBody(userId, request));
    }

    @PostMapping("/goal/preview")
    public ResponseEntity<GoalPreviewResponse> previewGoal(
            // 계산 자체엔 userId가 불필요하지만 /me 하위 엔드포인트라 인증을 강제하기 위해 받음
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody GoalPreviewRequest request) {
        return ResponseEntity.ok(profileService.previewGoal(request));
    }

    @PutMapping("/goal")
    public ResponseEntity<ProfileResponse> updateGoal(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody GoalRequest request) {
        return ResponseEntity.ok(profileService.updateGoal(userId, request));
    }

    @PostMapping("/onboarding/complete")
    public ResponseEntity<Void> completeOnboarding(@AuthenticationPrincipal Long userId) {
        profileService.completeOnboarding(userId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal Long userId) {
        profileService.deleteAccount(userId);
        return ResponseEntity.noContent().build();
    }
}
